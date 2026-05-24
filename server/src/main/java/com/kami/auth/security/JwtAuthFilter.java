package com.kami.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.common.Result;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwt;
    private final ObjectMapper om = new ObjectMapper();

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp,
                                    FilterChain chain) throws ServletException, IOException {
        String path = req.getRequestURI();
        // 仅对 /api/admin/** 走 admin JWT；登录接口放行
        if (path.startsWith("/api/admin/") && !path.equals("/api/admin/auth/login")) {
            String h = req.getHeader("Authorization");
            if (h == null || !h.startsWith("Bearer ")) {
                writeError(resp, ErrorCode.UNAUTHORIZED);
                return;
            }
            try {
                Claims c = jwt.parseAdmin(h.substring(7));
                AdminPrincipal p = new AdminPrincipal(
                        Long.valueOf(c.getSubject()),
                        c.get("u", String.class),
                        c.get("r", String.class));
                var auth = new UsernamePasswordAuthenticationToken(p, null, p.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (BizException e) {
                writeError(resp, e.getCode(), e.getMessage());
                return;
            } catch (Exception e) {
                log.warn("admin jwt parse fail: {}", e.getMessage());
                writeError(resp, ErrorCode.TOKEN_INVALID);
                return;
            }
        }
        chain.doFilter(req, resp);
    }

    private void writeError(HttpServletResponse resp, ErrorCode ec) throws IOException {
        writeError(resp, ec.getCode(), ec.getMessage());
    }

    private void writeError(HttpServletResponse resp, int code, String msg) throws IOException {
        resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        resp.setContentType("application/json;charset=utf-8");
        om.writeValue(resp.getOutputStream(), Result.fail(code, msg));
    }
}
