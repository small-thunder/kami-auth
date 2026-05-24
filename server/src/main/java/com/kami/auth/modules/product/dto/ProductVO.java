package com.kami.auth.modules.product.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ProductVO {
    private Long id;
    private String productKey;
    private String name;
    private String description;
    private String version;
    private String minSdkVersion;
    /** 公钥可对管理员展示 */
    private String rsaPubKey;
    private Integer maxDevicePerCard;
    private Integer heartbeatInterval;
    private Integer offlineTimeout;
    private Integer autoUnbindTimeout;
    private Byte status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
