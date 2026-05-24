package com.kami.auth.modules.card.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("card_key")
public class CardKey {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    /** 明文卡密 */
    private String cardNo;
    /** SHA256(cardNo) */
    private String cardHash;
    /** 1=时长 2=次数 3=不限 */
    private Byte cardType;
    private Integer duration;
    private Integer totalCount;
    private Integer usedCount;
    /** 0=未激活 1=已激活 2=已禁用 3=已过期 4=已耗尽 */
    private Byte status;
    private LocalDateTime activatedAt;
    private LocalDateTime expireAt;
    private String batchNo;
    private String remark;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    public static final byte STATUS_INACTIVE = 0;
    public static final byte STATUS_ACTIVE   = 1;
    public static final byte STATUS_DISABLED = 2;
    public static final byte STATUS_EXPIRED  = 3;
    public static final byte STATUS_EXHAUST  = 4;

    public static final byte TYPE_DURATION = 1;
    public static final byte TYPE_COUNT    = 2;
    public static final byte TYPE_UNLIMITED= 3;
}
