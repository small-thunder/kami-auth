/**
 * Kami-Auth Node SDK 核心。协议见 docs/API.md。
 */
import { randomUUID } from 'node:crypto';
import * as crypto from './crypto.js';
import { fromServerCode, KamiAuthError, NetworkError, ProtocolError } from './errors.js';
import { deviceFingerprint, deviceInfo } from './fingerprint.js';

const nowMs = () => Date.now();

export interface ClientOptions {
  serverUrl: string;
  productKey: string;
  productPubKeyPem: string;
  /** 后台「查看产品」中的 hmac_secret base64 */
  productHmacSecretB64: string;
  timeoutMs?: number;
  userAgent?: string;
}

export interface Envelope {
  productKey: string;
  ts: number;
  nonce: string;
  payload: string;
  sign: string;
  keyEnvelope?: string;
}

export interface ActivateResp {
  token: string;
  sessionKey: string;
  expireAt?: number;
  remainCount?: number;
  tokenTtl?: number;
  heartbeatInterval?: number;
  config?: Record<string, unknown>;
}

export interface HeartbeatResp {
  remainTtl?: number;
  remainCount?: number;
  expireAt?: number;
  serverTs?: number;
  config?: Record<string, unknown>;
}

export class Client {
  private readonly serverUrl: string;
  private readonly productKey: string;
  private readonly productPub: crypto.KeyObject;
  private readonly hmacBytes: Buffer;
  private readonly timeoutMs: number;
  private readonly userAgent: string;

  constructor(opts: ClientOptions) {
    this.serverUrl = opts.serverUrl.replace(/\/+$/, '');
    this.productKey = opts.productKey;
    this.productPub = crypto.loadRsaPublicPem(opts.productPubKeyPem);
    this.hmacBytes = crypto.b64decode(opts.productHmacSecretB64);
    this.timeoutMs = opts.timeoutMs ?? 8000;
    this.userAgent = opts.userAgent ?? 'kamiauth-node/1.0.0';
  }

  async activate(opts: {
    cardNo: string;
    fingerprint?: string;
    deviceName?: string;
    deviceInfo?: Record<string, unknown>;
  }): Promise<Session> {
    const fp = opts.fingerprint || deviceFingerprint();
    const info = opts.deviceInfo ?? deviceInfo();
    const { publicPem: clientPub, privatePem: clientPriv } = crypto.generateRsaKeypair();
    const clientPrivKey = crypto.loadRsaPrivatePem(clientPriv);

    const plain = Buffer.from(JSON.stringify({
      cardNo: opts.cardNo,
      deviceFingerprint: fp,
      deviceName: opts.deviceName ?? null,
      deviceInfo: info,
      clientPubKey: clientPub,
    }), 'utf-8');

    // hybrid encryption
    const reqAes = crypto.randomAesKey();
    const keyEnvelope = crypto.rsaOaepEncrypt(this.productPub, reqAes);
    const payload = crypto.aesGcmEncrypt(reqAes, plain);
    const ts = nowMs();
    const nonce = randomUUID();
    const signSrc = `${this.productKey}${ts}${nonce}${keyEnvelope}${payload}`;
    const env: Envelope = {
      productKey: this.productKey, ts, nonce, keyEnvelope, payload,
      sign: crypto.hmacSha256Hex(this.hmacBytes, signSrc),
    };

    const resp = await this.post('/api/client/activate', env);

    // 校验响应签名（产品 HMAC）
    const rs = `${resp.productKey}${resp.ts}${resp.nonce}${resp.keyEnvelope ?? ''}${resp.payload}`;
    if (!crypto.constantTimeEq(crypto.hmacSha256Hex(this.hmacBytes, rs), resp.sign)) {
      throw new ProtocolError(4001, 'activate 响应 sign 校验失败');
    }
    if (!resp.keyEnvelope) throw new ProtocolError(4004, 'activate 响应缺 keyEnvelope');
    const sessionKey = crypto.rsaOaepDecrypt(clientPrivKey, resp.keyEnvelope);
    const body: ActivateResp = JSON.parse(
      crypto.aesGcmDecrypt(sessionKey, resp.payload).toString('utf-8'));

    return new Session(this, body.token, sessionKey, fp, body);
  }

  async post(path: string, body: Envelope, bearer?: string): Promise<Envelope> {
    const url = this.serverUrl + path;
    const ac = new AbortController();
    const timer = setTimeout(() => ac.abort(), this.timeoutMs);
    let resp: Response;
    try {
      resp = await fetch(url, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json; charset=utf-8',
          'User-Agent': this.userAgent,
          ...(bearer ? { Authorization: `Bearer ${bearer}` } : {}),
        },
        body: JSON.stringify(body),
        signal: ac.signal,
      });
    } catch (e: any) {
      throw new NetworkError(5000, `网络异常: ${e?.message ?? e}`);
    } finally {
      clearTimeout(timer);
    }
    const text = await resp.text();
    let data: any;
    try { data = JSON.parse(text); }
    catch { throw new NetworkError(resp.status, `非 JSON 响应: ${text.slice(0, 200)}`); }
    if (data && typeof data === 'object' && 'code' in data && data.code !== 0 && !('payload' in data)) {
      throw fromServerCode(Number(data.code) ?? 5000, String(data.message ?? 'unknown'));
    }
    if (!resp.ok) throw new NetworkError(resp.status, `HTTP ${resp.status}: ${text.slice(0, 200)}`);
    return data as Envelope;
  }

  get _hmacBytes(): Buffer { return this.hmacBytes; }
  get _productKey(): string { return this.productKey; }
}

export class Session {
  readonly token: string;
  readonly sessionKey: Buffer;
  readonly fingerprint: string;
  expireAt?: number;
  remainCount?: number;
  readonly tokenTtl: number;
  readonly heartbeatInterval: number;
  readonly config: Record<string, unknown>;

  private heartbeatTimer?: NodeJS.Timeout;
  private stopped = false;

  constructor(
    private readonly client: Client,
    token: string,
    sessionKey: Buffer,
    fp: string,
    body: ActivateResp,
  ) {
    this.token = token;
    this.sessionKey = sessionKey;
    this.fingerprint = fp;
    this.expireAt = body.expireAt;
    this.remainCount = body.remainCount;
    this.tokenTtl = body.tokenTtl ?? 180;
    this.heartbeatInterval = body.heartbeatInterval ?? 60;
    this.config = body.config ?? {};
  }

  heartbeat(metrics?: Record<string, unknown>): Promise<HeartbeatResp> {
    return this.call('/api/client/heartbeat', {
      deviceFingerprint: this.fingerprint, metrics: metrics ?? {},
    });
  }

  async verify(context?: Record<string, unknown>): Promise<HeartbeatResp> {
    const r = await this.call('/api/client/verify', {
      deviceFingerprint: this.fingerprint, context: context ?? {},
    });
    if (r.remainCount !== undefined) this.remainCount = r.remainCount;
    if (r.expireAt !== undefined) this.expireAt = r.expireAt;
    return r;
  }

  async unbind(): Promise<void> {
    await this.call('/api/client/unbind', { deviceFingerprint: this.fingerprint });
    this.stopHeartbeatLoop();
  }

  startHeartbeatLoop(intervalSec?: number, onError?: (e: KamiAuthError) => void): void {
    if (this.heartbeatTimer) return;
    this.stopped = false;
    const delay = (intervalSec ?? this.heartbeatInterval) * 1000;
    const tick = async () => {
      if (this.stopped) return;
      try { await this.heartbeat(); }
      catch (e) { if (e instanceof KamiAuthError && onError) onError(e); }
      if (!this.stopped) this.heartbeatTimer = setTimeout(tick, delay);
    };
    this.heartbeatTimer = setTimeout(tick, delay);
  }

  stopHeartbeatLoop(): void {
    this.stopped = true;
    if (this.heartbeatTimer) clearTimeout(this.heartbeatTimer);
    this.heartbeatTimer = undefined;
  }

  private async call(path: string, plainObj: Record<string, unknown>): Promise<HeartbeatResp> {
    const plain = Buffer.from(JSON.stringify(plainObj), 'utf-8');
    const payload = crypto.aesGcmEncrypt(this.sessionKey, plain);
    const ts = nowMs();
    const nonce = randomUUID();
    const sign = crypto.hmacSha256Hex(this.sessionKey,
      `${this.client._productKey}${ts}${nonce}${payload}`);
    const env: Envelope = {
      productKey: this.client._productKey, ts, nonce, payload, sign,
    };
    const resp = await this.client.post(path, env, this.token);
    const rs = `${resp.productKey}${resp.ts}${resp.nonce}${resp.keyEnvelope ?? ''}${resp.payload}`;
    if (!crypto.constantTimeEq(crypto.hmacSha256Hex(this.sessionKey, rs), resp.sign)) {
      throw new ProtocolError(4001, '响应 sign 校验失败');
    }
    const bodyBytes = crypto.aesGcmDecrypt(this.sessionKey, resp.payload);
    return JSON.parse(bodyBytes.toString('utf-8')) as HeartbeatResp;
  }
}
