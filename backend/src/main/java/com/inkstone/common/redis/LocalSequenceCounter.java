package com.inkstone.common.redis;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** {@link SequenceCounter} 的进程内降级实现：过期按真实时间计算，过期的计数在后续调用时清理。 */
public class LocalSequenceCounter implements SequenceCounter {

    private final LongSupplier nanoTime;
    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    public LocalSequenceCounter() {
        this(System::nanoTime);
    }

    LocalSequenceCounter(LongSupplier nanoTime) {
        this.nanoTime = nanoTime;
    }

    @Override
    public long incrementBy(String key, int delta, Duration ttl) {
        checkDelta(delta);
        long now = nanoTime.getAsLong();
        counters.values().removeIf(counter -> counter.isExpired(now));
        long[] result = new long[1];
        counters.compute(key, (k, counter) -> {
            Counter current = counter == null || counter.isExpired(now) ? new Counter() : counter;
            current.value += delta;
            current.expiresAt = now + ttl.toNanos();
            result[0] = current.value;
            return current;
        });
        return result[0];
    }

    static void checkDelta(int delta) {
        if (delta < 1) {
            throw new IllegalArgumentException("delta must be >= 1");
        }
    }

    private static final class Counter {

        private long value;
        private volatile long expiresAt;

        boolean isExpired(long now) {
            return now - expiresAt >= 0;
        }
    }
}
