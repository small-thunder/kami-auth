package com.kami.auth.modules.product.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProductUpdateRequest {
    @Size(max = 128) private String name;
    @Size(max = 512) private String description;
    @Size(max = 32) private String version;
    @Size(max = 32) private String minSdkVersion;
    @Min(1) private Integer maxDevicePerCard;
    @Min(10) private Integer heartbeatInterval;
    @Min(30) private Integer offlineTimeout;
    @Min(0) private Integer autoUnbindTimeout;
    /** 0=禁用 1=启用 */
    private Byte status;
    @Size(max = 512) private String remark;
}
