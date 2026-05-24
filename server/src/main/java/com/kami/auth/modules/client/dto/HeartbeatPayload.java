package com.kami.auth.modules.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.Map;

/** 心跳/校验 明文 payload（AES-GCM 解密后） */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HeartbeatPayload {
    /** 必须与激活时一致，服务端做绑定校验 */
    private String deviceFingerprint;
    /** 客户端业务指标（cpu/mem/...） */
    private Map<String, Object> metrics;
    /** verify 时可携带业务上下文 */
    private Map<String, Object> context;
}
