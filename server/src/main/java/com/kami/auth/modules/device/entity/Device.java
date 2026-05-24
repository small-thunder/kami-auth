package com.kami.auth.modules.device.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device")
public class Device {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private Long cardId;
    private String deviceFingerprint;
    private String deviceName;
    /** JSON 字符串 */
    private String deviceInfo;
    private String sessionKeyEnc;
    private String sessionTokenHash;
    private String lastIp;
    private String lastIpRegion;
    private LocalDateTime bindAt;
    private LocalDateTime lastHeartbeatAt;
    private Byte onlineStatus;
    /** 0=已解绑 1=正常 2=已封禁 */
    private Byte status;
    private LocalDateTime unbindAt;
    private String unbindReason;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    public static final byte STATUS_UNBOUND = 0;
    public static final byte STATUS_NORMAL  = 1;
    public static final byte STATUS_BANNED  = 2;
}
