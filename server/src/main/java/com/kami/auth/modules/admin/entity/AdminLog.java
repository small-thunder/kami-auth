package com.kami.auth.modules.admin.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "admin_log", autoResultMap = true)
public class AdminLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long adminId;
    private String adminName;
    private String action;
    private String targetType;
    private String targetId;
    private String ip;
    private String userAgent;
    /** JSON 字符串 */
    private String requestData;
    private Byte result;
    private String error;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
