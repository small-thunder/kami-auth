package com.kami.auth.modules.client.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.Map;

/** 心跳/verify 响应明文 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HeartbeatResponsePayload {
    /** 剩余秒（时长卡），不限卡返回 -1 */
    private Long remainTtl;
    /** 剩余次数（次数卡） */
    private Integer remainCount;
    /** 到期时刻 epoch ms（时长卡） */
    private Long expireAt;
    /** 服务端时间戳，客户端可用于时间同步 */
    private Long serverTs;
    /** 加密下行的业务配置/指令 */
    private Map<String, Object> config;
}
