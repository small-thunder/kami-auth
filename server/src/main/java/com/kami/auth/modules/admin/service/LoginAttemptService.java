package com.kami.auth.modules.admin.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.kami.auth.config.KamiProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 登录失败计数：优先 Redis；无 Redis 时回退到本地 Caffeine
 */
@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private static final int MAX_FAIL = 5;
    private static final Duration LOCK_TTL = Duration.ofMinutes(15);
    private static final String KEY = "kami:admin:login:fail:";

    private final KamiProperties props;
    @Autowired(required = false)
    private StringRedisTemplate redis;

    private final Cache<String, AtomicInteger> local = Caffeine.newBuilder()
            .expireAfterWrite(LOCK_TTL).maximumSize(10_000).build();

    public boolean isLocked(String username) {
        return count(username) >= MAX_FAIL;
    }

    public int recordFail(String username) {
        if (redis != null) {
            String k = KEY + username;
            Long v = redis.opsForValue().increment(k);
            if (v != null && v == 1L) redis.expire(k, LOCK_TTL);
            return v == null ? 1 : v.intValue();
        }
        AtomicInteger ai = local.get(username, k -> new AtomicInteger(0));
        return ai.incrementAndGet();
    }

    public void recordSuccess(String username) {
        if (redis != null) redis.delete(KEY + username);
        else local.invalidate(username);
    }

    private int count(String username) {
        if (redis != null) {
            String v = redis.opsForValue().get(KEY + username);
            return v == null ? 0 : Integer.parseInt(v);
        }
        AtomicInteger ai = local.getIfPresent(username);
        return ai == null ? 0 : ai.get();
    }
}
