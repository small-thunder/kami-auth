package com.kami.auth.modules.log.controller;

import com.kami.auth.common.PageResult;
import com.kami.auth.common.Result;
import com.kami.auth.modules.log.entity.HeartbeatLog;
import com.kami.auth.modules.log.service.HeartbeatLogService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-客户端日志")
@RestController
@RequestMapping("/api/admin/heartbeats")
@RequiredArgsConstructor
public class HeartbeatLogController {

    private final HeartbeatLogService service;

    @GetMapping
    public Result<PageResult<HeartbeatLog>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long cardId,
            @RequestParam(required = false) Long deviceId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Byte result) {
        return Result.ok(PageResult.from(
                service.page(page, size, productId, cardId, deviceId, action, result)));
    }
}
