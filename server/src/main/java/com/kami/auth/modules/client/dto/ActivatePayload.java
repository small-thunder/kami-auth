package com.kami.auth.modules.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.Map;

/**
 * activate 明文 payload（RSA 解密后）
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ActivatePayload {
    /** 卡密明文 */
    private String cardNo;
    /** 设备指纹 SHA256(hex) */
    private String deviceFingerprint;
    /** 设备名（可选，前端展示） */
    private String deviceName;
    /** 设备硬件信息（os/cpu/mac/disk 等，JSON 对象） */
    private Map<String, Object> deviceInfo;
    /** 客户端临时生成的 RSA 公钥（PEM），服务端用它加密下发 sessionKey */
    private String clientPubKey;
}
