package com.kami.auth.modules.card.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.kami.auth.aspect.AuditLog;
import com.kami.auth.common.PageResult;
import com.kami.auth.common.Result;
import com.kami.auth.modules.card.dto.CardBatchCreateRequest;
import com.kami.auth.modules.card.dto.CardBatchOperationRequest;
import com.kami.auth.modules.card.dto.CardVO;
import com.kami.auth.modules.card.service.CardKeyService;
import com.kami.auth.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Tag(name = "后台-卡密")
@RestController
@RequestMapping("/api/admin/cards")
@RequiredArgsConstructor
public class CardKeyController {

    private final CardKeyService service;

    @GetMapping
    public Result<PageResult<CardVO>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) Byte status,
            @RequestParam(required = false) Byte cardType,
            @RequestParam(required = false) String keyword) {
        return Result.ok(PageResult.from(
                service.page(page, size, productId, batchNo, status, cardType, keyword)));
    }

    @Operation(summary = "批量生成卡密")
    @PostMapping("/batch")
    @AuditLog(value = "card.batchCreate", targetType = "card")
    public Result<List<CardVO>> batchCreate(@Valid @RequestBody CardBatchCreateRequest req) {
        return Result.ok(service.batchCreate(req, SecurityUtils.currentAdminId()));
    }

    @PostMapping("/batch/disable")
    @AuditLog(value = "card.batchDisable", targetType = "card")
    public Result<Integer> batchDisable(@Valid @RequestBody CardBatchOperationRequest req) {
        return Result.ok(service.batchDisable(req.getIds()));
    }

    @PostMapping("/batch/enable")
    @AuditLog(value = "card.batchEnable", targetType = "card")
    public Result<Integer> batchEnable(@Valid @RequestBody CardBatchOperationRequest req) {
        return Result.ok(service.batchEnable(req.getIds()));
    }

    @PostMapping("/batch/extend")
    @AuditLog(value = "card.batchExtend", targetType = "card")
    public Result<Integer> batchExtend(@Valid @RequestBody CardBatchOperationRequest req) {
        return Result.ok(service.batchExtend(req.getIds(),
                req.getExtendSeconds() == null ? 0 : req.getExtendSeconds()));
    }

    @DeleteMapping("/{id}")
    @AuditLog(value = "card.delete", targetType = "card", targetIdExpr = "#id")
    public Result<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return Result.ok();
    }

    @Operation(summary = "导出 CSV（按筛选条件，最多 50000 条）")
    @GetMapping(value = "/export.csv", produces = "text/csv")
    public void exportCsv(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) Byte status,
            @RequestParam(required = false) Byte cardType,
            @RequestParam(required = false) String keyword,
            HttpServletResponse resp) throws IOException {
        IPage<CardVO> p = service.page(1, 50_000, productId, batchNo, status, cardType, keyword);
        resp.setContentType("text/csv; charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=cards.csv");
        try (OutputStreamWriter w = new OutputStreamWriter(resp.getOutputStream(), StandardCharsets.UTF_8)) {
            w.write("\uFEFFid,cardNo,productId,productName,batchNo,cardType,duration,totalCount,usedCount,status,activatedAt,expireAt,createdAt\n");
            for (CardVO c : p.getRecords()) {
                w.write(csv(c.getId(), c.getCardNo(), c.getProductId(), c.getProductName(),
                        c.getBatchNo(), c.getCardType(), c.getDuration(), c.getTotalCount(),
                        c.getUsedCount(), c.getStatus(), c.getActivatedAt(), c.getExpireAt(),
                        c.getCreatedAt()));
                w.write('\n');
            }
        }
    }

    private String csv(Object... cols) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cols.length; i++) {
            if (i > 0) sb.append(',');
            Object v = cols[i];
            if (v == null) continue;
            String s = String.valueOf(v);
            if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0) {
                sb.append('"').append(s.replace("\"", "\"\"")).append('"');
            } else sb.append(s);
        }
        return sb.toString();
    }
}
