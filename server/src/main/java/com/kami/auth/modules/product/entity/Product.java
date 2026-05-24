package com.kami.auth.modules.product.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product")
public class Product {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productKey;
    private String name;
    private String description;
    private String version;
    private String minSdkVersion;
    /** PEM 明文公钥（下发给客户端） */
    private String rsaPubKey;
    /** master-key AES 加密后的私钥 */
    private String rsaPrivKey;
    /** master-key AES 加密后的 HMAC 密钥 */
    private String hmacSecret;
    private Integer maxDevicePerCard;
    private Integer heartbeatInterval;
    private Integer offlineTimeout;
    private Integer autoUnbindTimeout;
    private Byte status;
    private String remark;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
