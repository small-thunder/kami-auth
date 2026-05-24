package com.kami.auth.security.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.common.Result;
import com.kami.auth.config.KamiProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

/**
 * 客户端 API 限流：按"IP + path 类别"分桶。
 * <p>
 * 配置（application.yml -> kami.security.rate-limit）：
 * <pre>
 * rate-limit:
 *   enabled: true
 *   activate-rate-per-min: 10      # /api/client/activate
 *   heartbeat-rate-per-min: 600    # /api/client/heartbeat & verify & unbind
 *   admin-login-rate-per-min: 30   # /api/admin/auth/login
 * </pre>
 */
@Slf4j
@Component
@Order(0) // 比 Spring Security filter 更早
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final KamiProperties props;
    private final ObjectMapper om = new ObjectMapper();

    /** key = "<bucket-name>:<ip>"；最多缓存 5w 个 ip */
    private final Cache<String, TokenBucket> buckets = Caffeine.newBuilder()
            .maximumSize(50_000)
            .expireAfterAccess(Duration.ofMinutes(30))
            .build();

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws ServletException, IOException {
        if (!props.getSecurity().getRateLimit().isEnabled()) {
            chain.doFilter(req, resp); return;
        }
        String path = req.getRequestURI();
        Bucket b = pickBucket(path);
        if (b == null) { chain.doFilter(req, resp); return; }

        String ip = clientIp(req);
        TokenBucket bucket = buckets.get(b.name + ":" + ip,
                k -> TokenBucket.perMinute(b.perMinute));
        if (bucket.tryAcquire()) {
            chain.doFilter(req, resp);
        } else {
            writeRateLimited(resp, b.name);
        }
    }

    private Bucket pickBucket(String path) {
        var rl = props.getSecurity().getRateLimit();
        if (path.equals("/api/client/activate"))   return new Bucket("activate",    rl.getActivateRatePerMin());
        if (path.startsWith("/api/client/"))       return new Bucket("heartbeat",   rl.getHeartbeatRatePerMin());
        if (path.equals("/api/admin/auth/login"))  return new Bucket("admin-login", rl.getAdminLoginRatePerMin());
        return null;
    }

    private void writeRateLimited(HttpServletResponse resp, String bucket) throws IOException {
        log.warn("rate limit hit: {}", bucket);
        resp.setStatus(429);
        resp.setHeader("Retry-After", "60");
        resp.setContentType("application/json;charset=utf-8");
        var body = Result.fail(ErrorCode.RATE_LIMIT);
        resp.getWriter().write(om.writeValueAsString(body));
    }

    private static String clientIp(HttpServletRequest req) {
        String[] hs = {"X-Forwarded-For", "X-Real-IP"};
        for (String h : hs) {
            String v = req.getHeader(h);
            if (v != null && !v.isBlank()) {
                int c = v.indexOf(',');
                return (c > 0 ? v.substring(0, c) : v).trim();
            }
        }
        return req.getRemoteAddr();
    }

    private record Bucket(String name, long perMinute) { }
}
