package com.kami.auth.modules.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 客户端 ↔ 服务端通用信封
 * <pre>
 * {
 *   "productKey": "p_xxx",
 *   "ts":         1716528000000,
 *   "nonce":      "uuid-v4",
 *   "payload":    "<base64>",        // 加密后的实际业务参数
 *   "sign":       "<hex>"            // HMAC-SHA256(secret, productKey + ts + nonce + payload)
 * }
 * </pre>
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClientEnvelope {
    @NotBlank
    private String productKey;
    @NotNull
    private Long ts;
    @NotBlank
    private String nonce;
    @NotBlank
    private String payload;
    @NotBlank
    private String sign;
    /**
     * 仅在 activate 响应中出现：
     * RSA-OAEP-SHA256(clientPubKey, sessionKey)
     * 客户端先解出 sessionKey，再用它 AES-GCM 解 payload。
     */
    private String keyEnvelope;
}
