package com.kami.auth.modules.device.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class DeviceVO {
    private Long id;
    private Long productId;
    private Long cardId;
    private String cardNo;
    private String deviceFingerprint;
    private String deviceName;
    private String deviceInfo;
    private String lastIp;
    private String lastIpRegion;
    private LocalDateTime bindAt;
    private LocalDateTime lastHeartbeatAt;
    private Byte onlineStatus;
    private Byte status;
}
