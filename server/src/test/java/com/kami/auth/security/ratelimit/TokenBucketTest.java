package com.kami.auth.security.ratelimit;

import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenBucketTest {

    @Test
    void burst_then_throttle() throws Exception {
        // 60/min = 1/s，桶容量 10
        TokenBucket b = TokenBucket.perMinute(60);
        int ok = 0;
        for (int i = 0; i < 20; i++) if (b.tryAcquire()) ok++;
        // 桶初始满，前 10 个秒级请求应被放行；剩余应大多被限流
        assertTrue(ok >= 9 && ok <= 12, "burst should be ~10, got " + ok);
    }

    @Test
    void low_rate_per_minute_does_not_starve() {
        // 10/min：曾经的整数除法会把 ratePerSec 算成 0，这里验证修复后正常
        TokenBucket b = TokenBucket.perMinute(10);
        assertTrue(b.tryAcquire(), "首个请求必须放行");
    }

    @Test
    void concurrent_safety() throws Exception {
        TokenBucket b = new TokenBucket(1000, 1_000_000L /* 1ms */);
        AtomicInteger ok = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(16);
        for (int i = 0; i < 5000; i++) pool.submit(() -> {
            if (b.tryAcquire()) ok.incrementAndGet();
        });
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS));
        // 桶初始 1000；并发执行总数 5000；放行应 ≥ 1000 且 ≤ 5000
        assertTrue(ok.get() >= 1000, "got " + ok);
        assertTrue(ok.get() <= 5000, "got " + ok);
    }
}
