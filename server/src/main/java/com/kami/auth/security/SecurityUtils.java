package com.kami.auth.security;

import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {}

    public static AdminPrincipal currentAdmin() {
        var ctx = SecurityContextHolder.getContext().getAuthentication();
        if (ctx == null || !(ctx.getPrincipal() instanceof AdminPrincipal p)) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return p;
    }

    public static Long currentAdminId() {
        return currentAdmin().getId();
    }

    public static String clientIp(HttpServletRequest req) {
        String[] headers = {"X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP"};
        for (String h : headers) {
            String v = req.getHeader(h);
            if (v != null && !v.isBlank() && !"unknown".equalsIgnoreCase(v)) {
                int comma = v.indexOf(',');
                return (comma > 0 ? v.substring(0, comma) : v).trim();
            }
        }
        return req.getRemoteAddr();
    }
}
