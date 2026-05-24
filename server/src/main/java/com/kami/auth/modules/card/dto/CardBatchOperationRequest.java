package com.kami.auth.modules.card.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class CardBatchOperationRequest {
    @NotEmpty
    private List<Long> ids;
    /** 续期秒数（仅时长卡） */
    private Integer extendSeconds;
}
