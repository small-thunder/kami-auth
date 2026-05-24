package com.kami.auth.modules.device.controller;

import com.kami.auth.aspect.AuditLog;
import com.kami.auth.common.PageResult;
import com.kami.auth.common.Result;
import com.kami.auth.modules.device.dto.DeviceVO;
import com.kami.auth.modules.device.service.DeviceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "后台-设备")
@RestController
@RequestMapping("/api/admin/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService service;

    @GetMapping
    public Result<PageResult<DeviceVO>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long cardId,
            @RequestParam(required = false) Byte status,
            @RequestParam(required = false) Byte onlineStatus,
            @RequestParam(required = false) String fingerprint) {
        return Result.ok(PageResult.from(
                service.page(page, size, productId, cardId, status, onlineStatus, fingerprint)));
    }

    @PostMapping("/{id}/unbind")
    @AuditLog(value = "device.unbind", targetType = "device", targetIdExpr = "#id")
    public Result<Void> unbind(@PathVariable Long id,
                               @RequestParam(required = false) String reason) {
        service.unbind(id, reason == null ? "admin-force" : reason);
        return Result.ok();
    }

    @PostMapping("/{id}/ban")
    @AuditLog(value = "device.ban", targetType = "device", targetIdExpr = "#id")
    public Result<Void> ban(@PathVariable Long id,
                            @RequestParam(required = false) String reason) {
        service.ban(id, reason == null ? "admin-ban" : reason);
        return Result.ok();
    }
}
