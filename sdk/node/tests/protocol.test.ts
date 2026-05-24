/**
 * 协议端到端测试：Node 起一个 mock HTTP server 模拟 kami-auth 后端，
 * 用 SDK 走完 activate → heartbeat → verify → unbind。
 *
 * 运行：``npm test``
 */
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { createServer } from 'node:http';
import { AddressInfo } from 'node:net';

import { Client } from '../src/index.js';
import * as c from '../src/crypto.js';

interface FakeState {
  productKey: string;
  productHmac: Buffer;
  productPub: c.KeyObject;
  productPriv: c.KeyObject;
  sessionKey: Buffer | null;
  clientPub: c.KeyObject | null;
  token: string;
  unbound: boolean;
  cardNo: string;
}

function makeState(): { state: FakeState; pubPem: string; hmacB64: string } {
  const { publicPem, privatePem } = c.generateRsaKeypair();
  const hmac = c.randomAesKey();
  return {
    state: {
      productKey: 'p_demo',
      productHmac: hmac,
      productPub: c.loadRsaPublicPem(publicPem),
      productPriv: c.loadRsaPrivatePem(privatePem),
      sessionKey: null,
      clientPub: null,
      token: 'fake-jwt-token',
      unbound: false,
      cardNo: 'TEST-AAAA-BBBB-CCCC',
    },
    pubPem: publicPem,
    hmacB64: c.b64encode(hmac),
  };
}

function startServer(s: FakeState): Promise<{ url: string; close: () => Promise<void> }> {
  const srv = createServer((req, res) => {
    let body = '';
    req.on('data', (chunk) => (body += chunk));
    req.on('end', () => {
      try {
        const env = JSON.parse(body);
        const bearer = req.headers['authorization'] as string | undefined;
        let resp: unknown;
        if (req.url === '/api/client/activate') {
          const signSrc = `${env.productKey}${env.ts}${env.nonce}${env.keyEnvelope ?? ''}${env.payload}`;
          assert.equal(c.hmacSha256Hex(s.productHmac, signSrc), env.sign);
          const reqKey = c.rsaOaepDecrypt(s.productPriv, env.keyEnvelope);
          const plain = c.aesGcmDecrypt(reqKey, env.payload);
          const inner = JSON.parse(plain.toString('utf-8'));
          assert.equal(inner.cardNo, s.cardNo);
          s.clientPub = c.loadRsaPublicPem(inner.clientPubKey);
          s.sessionKey = c.randomAesKey();
          const respPlain = Buffer.from(JSON.stringify({
            token: s.token,
            sessionKey: c.b64encode(s.sessionKey),
            expireAt: 9_999_999_999_999,
            tokenTtl: 180,
            heartbeatInterval: 30,
          }), 'utf-8');
          const keyEnvelope = c.rsaOaepEncrypt(s.clientPub!, s.sessionKey);
          const payload = c.aesGcmEncrypt(s.sessionKey, respPlain);
          const ts = 1, nonce = 'n1';
          resp = {
            productKey: s.productKey, ts, nonce, keyEnvelope, payload,
            sign: c.hmacSha256Hex(s.productHmac,
              `${s.productKey}${ts}${nonce}${keyEnvelope}${payload}`),
          };
        } else if (req.url?.startsWith('/api/client/')) {
          assert.equal(bearer, `Bearer ${s.token}`);
          const signSrc = `${env.productKey}${env.ts}${env.nonce}${env.keyEnvelope ?? ''}${env.payload}`;
          assert.equal(c.hmacSha256Hex(s.sessionKey!, signSrc), env.sign);
          const plain = c.aesGcmDecrypt(s.sessionKey!, env.payload);
          const inner = JSON.parse(plain.toString('utf-8'));
          assert.equal(inner.deviceFingerprint, 'sha256:test-fp');
          if (req.url.endsWith('/unbind')) s.unbound = true;
          const respPlain = Buffer.from(JSON.stringify({
            remainTtl: 9999, expireAt: 9_999_999_999_999, serverTs: 1,
          }), 'utf-8');
          const payload = c.aesGcmEncrypt(s.sessionKey!, respPlain);
          const ts = 2, nonce = 'n2';
          resp = {
            productKey: s.productKey, ts, nonce, payload,
            sign: c.hmacSha256Hex(s.sessionKey!, `${s.productKey}${ts}${nonce}${payload}`),
          };
        } else {
          res.statusCode = 404; res.end(); return;
        }
        const data = JSON.stringify(resp);
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end(data);
      } catch (e: any) {
        const err = JSON.stringify({ code: 4001, message: String(e?.message ?? e) });
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end(err);
      }
    });
  });
  return new Promise((resolve) => {
    srv.listen(0, '127.0.0.1', () => {
      const addr = srv.address() as AddressInfo;
      resolve({
        url: `http://127.0.0.1:${addr.port}`,
        close: () => new Promise((r) => srv.close(() => r())),
      });
    });
  });
}

test('activate + heartbeat + verify + unbind round-trip', async () => {
  const { state, pubPem, hmacB64 } = makeState();
  const { url, close } = await startServer(state);
  try {
    const client = new Client({
      serverUrl: url,
      productKey: state.productKey,
      productPubKeyPem: pubPem,
      productHmacSecretB64: hmacB64,
    });
    const sess = await client.activate({ cardNo: state.cardNo, fingerprint: 'sha256:test-fp' });
    assert.equal(sess.token, state.token);
    assert.deepEqual(sess.sessionKey, state.sessionKey);
    assert.equal(sess.heartbeatInterval, 30);

    const hb = await sess.heartbeat({ cpu: 12 });
    assert.equal(hb.remainTtl, 9999);

    const v = await sess.verify({ a: 1 });
    assert.equal(v.remainTtl, 9999);

    await sess.unbind();
    assert.equal(state.unbound, true);
  } finally {
    await close();
  }
});
