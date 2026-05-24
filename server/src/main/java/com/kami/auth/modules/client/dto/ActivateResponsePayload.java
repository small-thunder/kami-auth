package com.kami.auth.modules.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * activate 响应明文（被 clientPubKey RSA 加密后塞进信封）
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ActivateResponsePayload {
    private String token;
    /** base64 编码的 AES-256 sessionKey */
    private String sessionKey;
    /** 卡密到期时刻（epoch ms），不限/次数卡为 null */
    private Long expireAt;
    /** 剩余次数（次数卡，null 表示非次数卡） */
    private Integer remainCount;
    /** 客户端 JWT TTL（秒） */
    private Integer tokenTtl;
    /** 心跳间隔建议（秒） */
    private Integer heartbeatInterval;
    /** 产品下行配置（业务自定义） */
    private Map<String, Object> config;
}
