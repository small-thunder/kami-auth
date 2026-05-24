package com.kami.auth.security.ratelimit;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 单线程友好的令牌桶（CAS）：每秒补 ``rate`` 个，桶容量 ``capacity``。
 * 内存占用 ≈ 24B / bucket，适合配合 Caffeine 大量缓存。
 */
public final class TokenBucket {

    private final long capacityNanos;     // capacity * nanosPerToken
    private final long nanosPerToken;     // 1e9 / rate
    private final long capacity;
    /** 上次"满桶时刻"；越小代表桶里 token 越多 */
    private final AtomicLong lastEmptyNanos;

    /**
     * @param capacity      令牌桶容量（突发上限）
     * @param nanosPerToken 平均补 1 个 token 所需的纳秒数
     *                      （例如 10/min → 60s*1e9/10 = 6_000_000_000）
     */
    public TokenBucket(long capacity, long nanosPerToken) {
        if (capacity <= 0 || nanosPerToken <= 0)
            throw new IllegalArgumentException("capacity/nanosPerToken must > 0");
        this.capacity = capacity;
        this.nanosPerToken = nanosPerToken;
        this.capacityNanos = capacity * nanosPerToken;
        this.lastEmptyNanos = new AtomicLong(System.nanoTime() - capacityNanos);
    }

    /** 便利构造：以 "每分钟 N 个" 创建（容量取 1/6 分钟 ≈ 10s 的额度）。 */
    public static TokenBucket perMinute(long perMinute) {
        long burst = Math.max(1, perMinute / 6);
        long nanosPerToken = 60_000_000_000L / Math.max(1, perMinute);
        return new TokenBucket(burst, nanosPerToken);
    }

    /** 尝试取一个 token；返回 true=放行，false=被限流。线程安全。 */
    public boolean tryAcquire() {
        long now = System.nanoTime();
        while (true) {
            long last = lastEmptyNanos.get();
            // 自从 last 起，可恢复 (now - last) 纳秒；折合 token = (now-last)/nanosPerToken
            long earliestAllowed = Math.max(last, now - capacityNanos);
            // 取一个 token 后的新时间戳
            long nextLast = earliestAllowed + nanosPerToken;
            if (nextLast > now) return false; // 桶空了
            if (lastEmptyNanos.compareAndSet(last, nextLast)) return true;
        }
    }

    public long getCapacity() { return capacity; }
}
