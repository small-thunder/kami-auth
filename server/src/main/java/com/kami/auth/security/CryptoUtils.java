package com.kami.auth.security;

import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * 加密工具类
 *
 * - AES-256-GCM     业务请求/响应加密 + 数据库敏感字段加密
 * - RSA-2048-OAEP   客户端激活阶段非对称加密 sessionKey
 * - HMAC-SHA256     签名
 * - SHA-256         指纹哈希
 *
 * 全部走 BouncyCastle，避免 JDK 内建实现的弱点。
 */
@Slf4j
public final class CryptoUtils {

    public static final String BC = BouncyCastleProvider.PROVIDER_NAME;

    private static final SecureRandom SR = new SecureRandom();
    private static final int GCM_IV_LEN = 12;
    private static final int GCM_TAG_BITS = 128;

    private CryptoUtils() {}

    // ============================== AES-GCM ==============================

    /**
     * AES-256-GCM 加密：输出 base64( iv(12) || cipher || tag )
     */
    public static String aesGcmEncrypt(byte[] key, byte[] plain) {
        try {
            byte[] iv = new byte[GCM_IV_LEN];
            SR.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding", BC);
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] enc = c.doFinal(plain);
            byte[] out = new byte[iv.length + enc.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(enc, 0, out, iv.length, enc.length);
            return Base64.getEncoder().encodeToString(out);
        } catch (GeneralSecurityException e) {
            log.error("aes-gcm encrypt fail", e);
            throw new BizException(ErrorCode.CRYPTO_ERROR, "AES 加密失败");
        }
    }

    public static String aesGcmEncrypt(byte[] key, String plainStr) {
        return aesGcmEncrypt(key, plainStr.getBytes(StandardCharsets.UTF_8));
    }

    public static byte[] aesGcmDecrypt(byte[] key, String b64) {
        try {
            byte[] all = Base64.getDecoder().decode(b64);
            if (all.length < GCM_IV_LEN + GCM_TAG_BITS / 8) {
                throw new IllegalArgumentException("ciphertext too short");
            }
            byte[] iv = new byte[GCM_IV_LEN];
            byte[] enc = new byte[all.length - GCM_IV_LEN];
            System.arraycopy(all, 0, iv, 0, GCM_IV_LEN);
            System.arraycopy(all, GCM_IV_LEN, enc, 0, enc.length);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding", BC);
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(GCM_TAG_BITS, iv));
            return c.doFinal(enc);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            log.warn("aes-gcm decrypt fail: {}", e.getMessage());
            throw new BizException(ErrorCode.DECRYPT_FAIL, "AES 解密失败");
        }
    }

    public static String aesGcmDecryptToString(byte[] key, String b64) {
        return new String(aesGcmDecrypt(key, b64), StandardCharsets.UTF_8);
    }

    public static byte[] randomAesKey() {
        byte[] k = new byte[32]; // AES-256
        SR.nextBytes(k);
        return k;
    }

    // ============================== RSA ==============================

    /**
     * RSA 密钥对（PEM 格式，便于存数据库 / 推送给客户端）
     */
    public record RsaKeyPair(String publicPem, String privatePem) {}

    public static RsaKeyPair generateRsaKeyPair(int keySize) {
        try {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA", BC);
            kpg.initialize(keySize, SR);
            KeyPair kp = kpg.generateKeyPair();
            String pub = pemWrap("PUBLIC KEY", kp.getPublic().getEncoded());
            String priv = pemWrap("PRIVATE KEY", kp.getPrivate().getEncoded());
            return new RsaKeyPair(pub, priv);
        } catch (NoSuchAlgorithmException | NoSuchProviderException e) {
            throw new BizException(ErrorCode.CRYPTO_ERROR, "RSA 密钥生成失败");
        }
    }

    public static PublicKey loadPublicKey(String pem) {
        try {
            byte[] der = pemUnwrap(pem);
            return KeyFactory.getInstance("RSA", BC).generatePublic(new X509EncodedKeySpec(der));
        } catch (GeneralSecurityException e) {
            throw new BizException(ErrorCode.CRYPTO_ERROR, "公钥加载失败: " + e.getMessage());
        }
    }

    public static PrivateKey loadPrivateKey(String pem) {
        try {
            byte[] der = pemUnwrap(pem);
            return KeyFactory.getInstance("RSA", BC).generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (GeneralSecurityException e) {
            throw new BizException(ErrorCode.CRYPTO_ERROR, "私钥加载失败: " + e.getMessage());
        }
    }

    public static String rsaOaepEncrypt(PublicKey pub, byte[] plain) {
        try {
            Cipher c = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding", BC);
            c.init(Cipher.ENCRYPT_MODE, pub, new OAEPParameterSpec(
                    "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT));
            return Base64.getEncoder().encodeToString(c.doFinal(plain));
        } catch (GeneralSecurityException e) {
            throw new BizException(ErrorCode.CRYPTO_ERROR, "RSA 加密失败");
        }
    }

    public static byte[] rsaOaepDecrypt(PrivateKey priv, String b64) {
        try {
            Cipher c = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding", BC);
            c.init(Cipher.DECRYPT_MODE, priv, new OAEPParameterSpec(
                    "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT));
            return c.doFinal(Base64.getDecoder().decode(b64));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            log.warn("rsa decrypt fail: {}", e.getMessage());
            throw new BizException(ErrorCode.DECRYPT_FAIL, "RSA 解密失败");
        }
    }

    // ============================== HMAC / Hash ==============================

    public static String hmacSha256(byte[] secret, String data) {
        try {
            Mac m = Mac.getInstance("HmacSHA256", BC);
            m.init(new SecretKeySpec(secret, "HmacSHA256"));
            return hex(m.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new BizException(ErrorCode.CRYPTO_ERROR, "HMAC 失败");
        }
    }

    public static String hmacSha256(String secret, String data) {
        return hmacSha256(secret.getBytes(StandardCharsets.UTF_8), data);
    }

    /** 常量时间比较，防 timing attack */
    public static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        if (a.length() != b.length()) return false;
        int diff = 0;
        for (int i = 0; i < a.length(); i++) diff |= a.charAt(i) ^ b.charAt(i);
        return diff == 0;
    }

    public static String sha256Hex(String data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest(data.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new BizException(ErrorCode.CRYPTO_ERROR, "SHA-256 失败");
        }
    }

    public static String sha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new BizException(ErrorCode.CRYPTO_ERROR, "SHA-256 失败");
        }
    }

    // ============================== Helpers ==============================

    private static String pemWrap(String label, byte[] der) {
        String b64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(der);
        return "-----BEGIN " + label + "-----\n" + b64 + "\n-----END " + label + "-----";
    }

    private static byte[] pemUnwrap(String pem) {
        String body = pem.replaceAll("-----BEGIN [^-]+-----", "")
                .replaceAll("-----END [^-]+-----", "")
                .replaceAll("\\s+", "");
        return Base64.getDecoder().decode(body);
    }

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    public static String hex(byte[] bs) {
        char[] out = new char[bs.length * 2];
        for (int i = 0; i < bs.length; i++) {
            int v = bs[i] & 0xff;
            out[i * 2] = HEX[v >>> 4];
            out[i * 2 + 1] = HEX[v & 0x0f];
        }
        return new String(out);
    }

    public static byte[] unhex(String s) {
        int len = s.length();
        byte[] out = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            out[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i + 1), 16));
        }
        return out;
    }

    public static SecretKey toAesKey(byte[] key) {
        return new SecretKeySpec(key, "AES");
    }

    public static byte[] base64Decode(String s) {
        return Base64.getDecoder().decode(s);
    }

    public static String base64Encode(byte[] b) {
        return Base64.getEncoder().encodeToString(b);
    }
}
