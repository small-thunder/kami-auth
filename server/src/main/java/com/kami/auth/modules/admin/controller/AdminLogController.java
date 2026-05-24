package com.kami.auth.modules.admin.controller;

import com.kami.auth.common.PageResult;
import com.kami.auth.common.Result;
import com.kami.auth.modules.admin.entity.AdminLog;
import com.kami.auth.modules.admin.service.AdminLogService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-审计日志")
@RestController
@RequestMapping("/api/admin/logs")
@RequiredArgsConstructor
public class AdminLogController {

    private final AdminLogService service;

    @GetMapping
    public Result<PageResult<AdminLog>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) Long adminId,
            @RequestParam(required = false) String action) {
        return Result.ok(PageResult.from(service.page(page, size, adminId, action)));
    }
}
