package com.kami.auth.modules.log.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("heartbeat_log")
public class HeartbeatLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private Long cardId;
    private Long deviceId;
    private String fingerprint;
    private String ip;
    private String action;
    private Byte result;
    private String code;
    private String message;
    private Integer latencyMs;
    private String payload;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
