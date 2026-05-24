package com.kami.auth.security;

import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.config.KamiProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * 用 master-key 加密 / 解密落库的敏感字段（产品 RSA 私钥、HMAC secret 等）。
 */
@Component
@RequiredArgsConstructor
public class DbCipher {

    private final KamiProperties props;
    private byte[] masterKey;

    @PostConstruct
    void init() {
        String k = props.getCrypto() == null ? null : props.getCrypto().getDbAesKey();
        if (k == null || k.isBlank()) {
            throw new BizException(ErrorCode.CRYPTO_ERROR, "kami.crypto.db-aes-key 未配置");
        }
        byte[] raw = k.getBytes(StandardCharsets.UTF_8);
        if (raw.length != 32) {
            throw new BizException(ErrorCode.CRYPTO_ERROR,
                    "kami.crypto.db-aes-key 必须是 32 字节，当前 " + raw.length);
        }
        this.masterKey = raw;
    }

    public String encrypt(String plain) {
        if (plain == null) return null;
        return CryptoUtils.aesGcmEncrypt(masterKey, plain);
    }

    public String decrypt(String enc) {
        if (enc == null) return null;
        return CryptoUtils.aesGcmDecryptToString(masterKey, enc);
    }
}
