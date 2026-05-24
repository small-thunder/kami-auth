package com.kami.auth.modules.card.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CardBatchCreateRequest {
    @NotNull
    private Long productId;
    /** 1=时长 2=次数 3=不限 */
    @NotNull @Min(1) @Max(3)
    private Byte cardType;
    /** 时长卡：秒数 */
    @Min(0)
    private Integer duration = 0;
    /** 次数卡：总次数 */
    @Min(0)
    private Integer totalCount = 0;
    @Min(1) @Max(10000)
    private Integer count = 1;
    @Size(max = 64)
    private String batchNo;
    /** 卡号长度（XXXX-XXXX-XXXX 形式三段，长度≥12） */
    @Min(12) @Max(64)
    private Integer cardLength = 16;
    @Size(max = 512)
    private String remark;
}
