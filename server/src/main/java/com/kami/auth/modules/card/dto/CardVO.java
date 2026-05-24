package com.kami.auth.modules.card.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CardVO {
    private Long id;
    private Long productId;
    private String productName;
    private String cardNo;
    private Byte cardType;
    private Integer duration;
    private Integer totalCount;
    private Integer usedCount;
    private Byte status;
    private LocalDateTime activatedAt;
    private LocalDateTime expireAt;
    private String batchNo;
    private String remark;
    private LocalDateTime createdAt;
}
