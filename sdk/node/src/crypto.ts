/**
 * 加密原语：与 server CryptoUtils.java / py kamiauth.crypto 一一对应。
 * 全部基于 Node 内置 ``node:crypto``，零额外依赖。
 */
import {
  createCipheriv, createDecipheriv, createHmac, createPublicKey, createPrivateKey,
  generateKeyPairSync, publicEncrypt, privateDecrypt, randomBytes, timingSafeEqual,
  constants, createHash,
} from 'node:crypto';
import type { KeyObject } from 'node:crypto';

export type { KeyObject };

const GCM_IV_LEN = 12;
const GCM_TAG_LEN = 16;
export const RSA_KEY_BITS = 2048;

// ============================== AES-GCM ==============================

export function aesGcmEncrypt(key: Buffer, plain: Buffer): string {
  if (key.length !== 32) throw new Error(`AES-256 key must be 32 bytes, got ${key.length}`);
  const iv = randomBytes(GCM_IV_LEN);
  const cipher = createCipheriv('aes-256-gcm', key, iv);
  const enc = Buffer.concat([cipher.update(plain), cipher.final()]);
  const tag = cipher.getAuthTag();
  return Buffer.concat([iv, enc, tag]).toString('base64');
}

export function aesGcmDecrypt(key: Buffer, b64: string): Buffer {
  const raw = Buffer.from(b64, 'base64');
  if (raw.length < GCM_IV_LEN + GCM_TAG_LEN) throw new Error('ciphertext too short');
  const iv = raw.subarray(0, GCM_IV_LEN);
  const tag = raw.subarray(raw.length - GCM_TAG_LEN);
  const enc = raw.subarray(GCM_IV_LEN, raw.length - GCM_TAG_LEN);
  const decipher = createDecipheriv('aes-256-gcm', key, iv);
  decipher.setAuthTag(tag);
  return Buffer.concat([decipher.update(enc), decipher.final()]);
}

export function randomAesKey(): Buffer { return randomBytes(32); }

// ============================== RSA ==============================

export function generateRsaKeypair(bits = RSA_KEY_BITS): { publicPem: string; privatePem: string } {
  const { publicKey, privateKey } = generateKeyPairSync('rsa', {
    modulusLength: bits,
    publicKeyEncoding:  { type: 'spki',  format: 'pem' },
    privateKeyEncoding: { type: 'pkcs8', format: 'pem' },
  });
  return { publicPem: publicKey, privatePem: privateKey };
}

export function loadRsaPublicPem(pem: string): KeyObject  { return createPublicKey(pem); }
export function loadRsaPrivatePem(pem: string): KeyObject { return createPrivateKey(pem); }

const OAEP_OPTIONS = (key: KeyObject) => ({
  key,
  padding: constants.RSA_PKCS1_OAEP_PADDING,
  oaepHash: 'sha256' as const,
});

export function rsaOaepEncrypt(pub: KeyObject, plain: Buffer): string {
  return publicEncrypt(OAEP_OPTIONS(pub), plain).toString('base64');
}
export function rsaOaepDecrypt(priv: KeyObject, b64: string): Buffer {
  return privateDecrypt(OAEP_OPTIONS(priv), Buffer.from(b64, 'base64'));
}

// ============================== HMAC / Hash ==============================

export function hmacSha256Hex(secret: Buffer, data: string): string {
  return createHmac('sha256', secret).update(data, 'utf8').digest('hex');
}

export function constantTimeEq(a: string, b: string): boolean {
  if (a == null || b == null) return false;
  const ba = Buffer.from(a, 'utf8');
  const bb = Buffer.from(b, 'utf8');
  if (ba.length !== bb.length) return false;
  return timingSafeEqual(ba, bb);
}

export function sha256Hex(s: string): string {
  return createHash('sha256').update(s, 'utf8').digest('hex');
}

export const b64decode = (s: string) => Buffer.from(s, 'base64');
export const b64encode = (b: Buffer) => b.toString('base64');
