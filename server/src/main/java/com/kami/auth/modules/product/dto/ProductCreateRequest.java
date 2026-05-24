package com.kami.auth.modules.product.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProductCreateRequest {
    @NotBlank @Size(max = 128)
    private String name;
    @Size(max = 512)
    private String description;
    @Size(max = 32)
    private String version;
    @Size(max = 32)
    private String minSdkVersion;
    @Min(1)
    private Integer maxDevicePerCard = 1;
    @Min(10)
    private Integer heartbeatInterval = 60;
    @Min(30)
    private Integer offlineTimeout = 300;
    @Min(0)
    private Integer autoUnbindTimeout = 0;
    @Size(max = 512)
    private String remark;
}
