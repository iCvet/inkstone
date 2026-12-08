package com.inkstone.common.redis;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * {@link RateLimiter} 的进程内降级实现（api.md 1.14）：每实例各自计数，门限按实例数折算（{@code ceil(limit / instanceCount)}，
 * 技术配置 {@code inkstone.redis.fallback.instance-count}，演示期 1 个实例即原值）。
 */
public class LocalRateLimiter implements RateLimiter {

    /** 键数超过该值时顺带清理已过期的窗口，防止内存随来源 IP 增长。 */
    private static final int CLEANUP_THRESHOLD = 10_000;

    private final int instanceCount;
    private final LongSupplier nanoTime;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public LocalRateLimiter(int instanceCount) {
        this(instanceCount, System::nanoTime);
    }

    LocalRateLimiter(int instanceCount, LongSupplier nanoTime) {
        if (instanceCount < 1) {
            throw new IllegalArgumentException("instanceCount must be >= 1");
        }
        this.instanceCount = instanceCount;
        this.nanoTime = nanoTime;
    }

    @Override
    public boolean tryAcquire(String key, int limit, Duration window) {
        RateLimits.check(limit, window);
        int localLimit = Math.ceilDiv(limit, instanceCount);
        long now = nanoTime.getAsLong();
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.values().removeIf(w -> w.isIdle(now));
        }
        return windows.computeIfAbsent(key, k -> new Window()).tryAcquire(now, localLimit, window.toNanos());
    }

    private static final class Window {

        private final Deque<Long> hits = new ArrayDeque<>();
        private long expiresAt;

        synchronized boolean tryAcquire(long now, int limit, long windowNanos) {
            while (!hits.isEmpty() && now - hits.peekFirst() >= windowNanos) {
                hits.pollFirst();
            }
            expiresAt = now + windowNanos;
            if (hits.size() >= limit) {
                return false;
            }
            hits.addLast(now);
            return true;
        }

        synchronized boolean isIdle(long now) {
            return now - expiresAt >= 0;
        }
    }
}
