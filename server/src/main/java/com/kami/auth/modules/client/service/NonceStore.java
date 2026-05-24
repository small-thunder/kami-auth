package com.kami.auth.modules.client.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.config.KamiProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 防重放 nonce：
 * - 优先 Redis SETNX TTL（多实例安全）
 * - 失败/未配置时回退 Caffeine（仅单实例）
 *
 * key = "kami:nonce:" + productKey + ":" + nonce
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NonceStore {

    private static final String PREFIX = "kami:nonce:";

    private final KamiProperties props;
    @Autowired(required = false)
    private StringRedisTemplate redis;

    private final Cache<String, Boolean> local = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(15))
            .maximumSize(1_000_000)
            .build();

    /**
     * 校验时间戳 + nonce 唯一性。校验失败抛出 BizException。
     */
    public void checkAndConsume(String productKey, long ts, String nonce) {
        long now = System.currentTimeMillis();
        long windowMs = (long) props.getSecurity().getRequestTtlSeconds() * 1000;
        if (Math.abs(now - ts) > windowMs) {
            throw new BizException(ErrorCode.TIMESTAMP_INVALID,
                    "请求时间戳偏差 " + (now - ts) + "ms 超过窗口");
        }
        String key = PREFIX + productKey + ":" + nonce;
        Duration ttl = Duration.ofSeconds(props.getSecurity().getRequestTtlSeconds() * 2L);

        if (redis != null) {
            try {
                Boolean ok = redis.opsForValue().setIfAbsent(key, "1", ttl);
                if (Boolean.FALSE.equals(ok)) {
                    throw new BizException(ErrorCode.NONCE_REUSED);
                }
                return;
            } catch (BizException e) {
                throw e;
            } catch (Exception e) {
                log.warn("redis nonce check fail, fallback to local: {}", e.getMessage());
            }
        }
        // Caffeine fallback
        Boolean exists = local.getIfPresent(key);
        if (Boolean.TRUE.equals(exists)) {
            throw new BizException(ErrorCode.NONCE_REUSED);
        }
        local.put(key, Boolean.TRUE);
    }
}
