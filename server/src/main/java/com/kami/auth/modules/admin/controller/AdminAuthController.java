package com.kami.auth.modules.admin.controller;

import com.kami.auth.aspect.AuditLog;
import com.kami.auth.common.Result;
import com.kami.auth.modules.admin.dto.AdminInfoVO;
import com.kami.auth.modules.admin.dto.ChangePasswordRequest;
import com.kami.auth.modules.admin.dto.LoginRequest;
import com.kami.auth.modules.admin.dto.LoginResponse;
import com.kami.auth.modules.admin.service.AdminUserService;
import com.kami.auth.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "后台-认证")
@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminUserService service;

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        return Result.ok(service.login(req, SecurityUtils.clientIp(http)));
    }

    @Operation(summary = "当前用户信息")
    @GetMapping("/me")
    public Result<AdminInfoVO> me() {
        return Result.ok(service.me(SecurityUtils.currentAdminId()));
    }

    @Operation(summary = "修改密码")
    @AuditLog(value = "admin.changePassword", targetType = "admin")
    @PostMapping("/change-password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        service.changePassword(SecurityUtils.currentAdminId(), req.getOldPassword(), req.getNewPassword());
        return Result.ok();
    }

    @Operation(summary = "登出（前端清 token 即可，本接口仅记录审计）")
    @AuditLog(value = "admin.logout", targetType = "admin")
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok();
    }
}
