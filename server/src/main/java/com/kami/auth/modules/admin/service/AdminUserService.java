package com.kami.auth.modules.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.config.KamiProperties;
import com.kami.auth.modules.admin.dto.AdminInfoVO;
import com.kami.auth.modules.admin.dto.LoginRequest;
import com.kami.auth.modules.admin.dto.LoginResponse;
import com.kami.auth.modules.admin.entity.AdminUser;
import com.kami.auth.modules.admin.mapper.AdminUserMapper;
import com.kami.auth.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final AdminUserMapper mapper;
    private final JwtService jwtService;
    private final PasswordEncoder encoder;
    private final LoginAttemptService loginAttempt;
    private final KamiProperties props;

    public LoginResponse login(LoginRequest req, String ip) {
        if (loginAttempt.isLocked(req.getUsername())) {
            throw new BizException(ErrorCode.LOGIN_LOCKED);
        }
        AdminUser u = mapper.selectOne(new LambdaQueryWrapper<AdminUser>()
                .eq(AdminUser::getUsername, req.getUsername()));
        if (u == null || u.getStatus() == null || u.getStatus() == 0) {
            int n = loginAttempt.recordFail(req.getUsername());
            log.warn("login fail (no-such-user / disabled) user={} attempts={}", req.getUsername(), n);
            throw new BizException(ErrorCode.LOGIN_FAIL);
        }
        if (!encoder.matches(req.getPassword(), u.getPassword())) {
            int n = loginAttempt.recordFail(req.getUsername());
            log.warn("login fail (bad-password) user={} attempts={}", req.getUsername(), n);
            throw new BizException(ErrorCode.LOGIN_FAIL);
        }
        loginAttempt.recordSuccess(req.getUsername());

        u.setLastLoginAt(LocalDateTime.now());
        u.setLastLoginIp(ip);
        mapper.updateById(u);

        String token = jwtService.issueAdmin(u.getId(), u.getUsername(), u.getRole());
        long expireAt = Instant.now()
                .plus(Duration.ofMinutes(props.getJwt().getAdminTtlMinutes()))
                .toEpochMilli();
        return LoginResponse.builder()
                .token(token).expireAt(expireAt)
                .user(toVO(u)).build();
    }

    public AdminInfoVO me(Long id) {
        AdminUser u = mapper.selectById(id);
        if (u == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "管理员不存在");
        return toVO(u);
    }

    public void changePassword(Long id, String oldPwd, String newPwd) {
        AdminUser u = mapper.selectById(id);
        if (u == null) throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "管理员不存在");
        if (!encoder.matches(oldPwd, u.getPassword())) {
            throw new BizException(ErrorCode.LOGIN_FAIL, "原密码错误");
        }
        if (oldPwd.equals(newPwd)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "新密码不能与原密码相同");
        }
        u.setPassword(encoder.encode(newPwd));
        mapper.updateById(u);
    }

    public AdminInfoVO toVO(AdminUser u) {
        return AdminInfoVO.builder()
                .id(u.getId()).username(u.getUsername())
                .nickname(u.getNickname()).role(u.getRole())
                .lastLoginAt(u.getLastLoginAt()).build();
    }
}
