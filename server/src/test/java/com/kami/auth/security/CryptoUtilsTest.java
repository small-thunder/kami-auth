package com.kami.auth.security;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Security;

import static org.junit.jupiter.api.Assertions.*;

class CryptoUtilsTest {

    @BeforeAll
    static void bc() {
        Security.addProvider(new org.bouncycastle.jce.provider.BouncyCastleProvider());
    }

    @Test
    void aesGcm_roundtrip() {
        byte[] key = CryptoUtils.randomAesKey();
        String plain = "{\"msg\":\"hello\",\"n\":12345}";
        String b64 = CryptoUtils.aesGcmEncrypt(key, plain);
        String back = CryptoUtils.aesGcmDecryptToString(key, b64);
        assertEquals(plain, back);
    }

    @Test
    void aesGcm_tamperDetected() {
        byte[] key = CryptoUtils.randomAesKey();
        String b64 = CryptoUtils.aesGcmEncrypt(key, "x");
        // 翻一个字节，必触发 GCM tag 校验失败
        char[] chars = b64.toCharArray();
        chars[chars.length - 2] = chars[chars.length - 2] == 'A' ? 'B' : 'A';
        String tampered = new String(chars);
        assertThrows(RuntimeException.class,
                () -> CryptoUtils.aesGcmDecryptToString(key, tampered));
    }

    @Test
    void rsaOaep_roundtrip() {
        CryptoUtils.RsaKeyPair kp = CryptoUtils.generateRsaKeyPair(2048);
        PublicKey pub = CryptoUtils.loadPublicKey(kp.publicPem());
        PrivateKey priv = CryptoUtils.loadPrivateKey(kp.privatePem());
        byte[] sessionKey = CryptoUtils.randomAesKey();
        String enc = CryptoUtils.rsaOaepEncrypt(pub, sessionKey);
        byte[] dec = CryptoUtils.rsaOaepDecrypt(priv, enc);
        assertArrayEquals(sessionKey, dec);
    }

    @Test
    void hmac_stable_and_constantTimeEquals() {
        String secret = "abc-secret-32-byte-padding-test!";
        String data = "p_xxx" + 1716528000000L + "uuid-v4" + "payload-base64";
        String s1 = CryptoUtils.hmacSha256(secret, data);
        String s2 = CryptoUtils.hmacSha256(secret, data);
        assertEquals(s1, s2);
        assertTrue(CryptoUtils.constantTimeEquals(s1, s2));
        assertFalse(CryptoUtils.constantTimeEquals(s1, s2 + "x"));
        assertFalse(CryptoUtils.constantTimeEquals(s1, null));
    }

    @Test
    void sha256_stable() {
        String a = CryptoUtils.sha256Hex("AAAA-BBBB-CCCC");
        String b = CryptoUtils.sha256Hex("AAAA-BBBB-CCCC");
        assertEquals(a, b);
        assertEquals(64, a.length()); // hex = 32 bytes * 2
    }

    /**
     * 协议联调：完整模拟一次 activate 请求 + 响应的加密链路（不依赖 DB / Spring）
     * 这是 SDK 实现的权威参考。
     */
    @Test
    void activateProtocol_endToEnd() throws Exception {
        // ---- 服务端持有的产品密钥 ----
        CryptoUtils.RsaKeyPair productKp = CryptoUtils.generateRsaKeyPair(2048);
        byte[] productHmac = "this-is-a-32-byte-product-hmac!!".getBytes(StandardCharsets.UTF_8);
        String productKey = "p_demo";

        // ---- 客户端构造请求（混合加密：reqAesKey + RSA(productPub) + AES(payload)）----
        CryptoUtils.RsaKeyPair clientKp = CryptoUtils.generateRsaKeyPair(2048);
        String requestPlain = "{\"cardNo\":\"X\",\"deviceFingerprint\":\"fp\",\"clientPubKey\":\""
                + clientKp.publicPem().replace("\n", "\\n") + "\"}";
        byte[] reqAesKey = CryptoUtils.randomAesKey();
        String reqKeyEnvelope = CryptoUtils.rsaOaepEncrypt(
                CryptoUtils.loadPublicKey(productKp.publicPem()), reqAesKey);
        String reqPayload = CryptoUtils.aesGcmEncrypt(reqAesKey,
                requestPlain.getBytes(StandardCharsets.UTF_8));
        long ts = System.currentTimeMillis();
        String nonce = java.util.UUID.randomUUID().toString();
        String reqSign = CryptoUtils.hmacSha256(productHmac,
                productKey + ts + nonce + reqKeyEnvelope + reqPayload);

        // ---- 服务端校验+解密 ----
        String expected = CryptoUtils.hmacSha256(productHmac,
                productKey + ts + nonce + reqKeyEnvelope + reqPayload);
        assertTrue(CryptoUtils.constantTimeEquals(expected, reqSign));
        byte[] gotReqAesKey = CryptoUtils.rsaOaepDecrypt(
                CryptoUtils.loadPrivateKey(productKp.privatePem()), reqKeyEnvelope);
        assertArrayEquals(reqAesKey, gotReqAesKey);
        String decReq = CryptoUtils.aesGcmDecryptToString(gotReqAesKey, reqPayload);
        assertEquals(requestPlain, decReq);

        // ---- 服务端构造响应（混合加密）----
        byte[] sessionKey = CryptoUtils.randomAesKey();
        String responsePlain = "{\"token\":\"eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.fake\","
                + "\"sessionKey\":\"" + CryptoUtils.base64Encode(sessionKey) + "\","
                + "\"tokenTtl\":180,\"heartbeatInterval\":60}";
        String keyEnvelope = CryptoUtils.rsaOaepEncrypt(
                CryptoUtils.loadPublicKey(clientKp.publicPem()), sessionKey);
        String respPayload = CryptoUtils.aesGcmEncrypt(sessionKey,
                responsePlain.getBytes(StandardCharsets.UTF_8));
        long respTs = System.currentTimeMillis();
        String respNonce = java.util.UUID.randomUUID().toString();
        String respSign = CryptoUtils.hmacSha256(productHmac,
                productKey + respTs + respNonce + keyEnvelope + respPayload);

        // ---- 客户端校验+解密 ----
        String respExpected = CryptoUtils.hmacSha256(productHmac,
                productKey + respTs + respNonce + keyEnvelope + respPayload);
        assertTrue(CryptoUtils.constantTimeEquals(respExpected, respSign));
        byte[] gotSessionKey = CryptoUtils.rsaOaepDecrypt(
                CryptoUtils.loadPrivateKey(clientKp.privatePem()), keyEnvelope);
        assertArrayEquals(sessionKey, gotSessionKey);
        String back = CryptoUtils.aesGcmDecryptToString(gotSessionKey, respPayload);
        assertEquals(responsePlain, back);
    }

    /**
     * 模拟 heartbeat 链路：只用 sessionKey AES + HMAC
     */
    @Test
    void heartbeatProtocol_endToEnd() {
        byte[] sessionKey = CryptoUtils.randomAesKey();
        String productKey = "p_demo";
        long ts = System.currentTimeMillis();
        String nonce = java.util.UUID.randomUUID().toString();
        String plain = "{\"deviceFingerprint\":\"fp\",\"metrics\":{\"cpu\":12}}";
        String payload = CryptoUtils.aesGcmEncrypt(sessionKey, plain);
        String sign = CryptoUtils.hmacSha256(sessionKey, productKey + ts + nonce + payload);

        // server side
        String expected = CryptoUtils.hmacSha256(sessionKey, productKey + ts + nonce + payload);
        assertTrue(CryptoUtils.constantTimeEquals(expected, sign));
        String got = CryptoUtils.aesGcmDecryptToString(sessionKey, payload);
        assertEquals(plain, got);
    }
}
