package com.inkstone.account.service;

import com.inkstone.common.redis.SessionCache;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 本实例最近注销的会话（只记令牌摘要）：Redis 短暂不可用时删除缓存会静默失败，并发请求也可能在删除之后把旧会话行写回缓存，因此这些会话的缓存一律不
 * 采信，改为查库。会话行删除之后才登记。
 *
 * <p>保留时长覆盖缓存条目的最长可用期，过期的在下次登记时清理。条数有上限；达到上限时不丢弃已有记录，而是在一个保留时长内不采信任何会话缓存（退化为直接查库，
 * 与 Redis 不可用时相同）。
 */
@Component
class ClosedSessions {

    /** 缓存条目从查库时刻起最多可用 {@link SessionCache#TTL}；加倍是为系统时钟校准留余量。 */
    static final Duration RETENTION = SessionCache.TTL.multipliedBy(2);

    static final int MAX_ENTRIES = 10_000;

    private static final Logger log = LoggerFactory.getLogger(ClosedSessions.class);

    private final LongSupplier nanoTime;
    private final ConcurrentMap<String, Long> closedAtNanos = new ConcurrentHashMap<>();

    /** 最近一次因条数已满而未能登记的时刻；没有时为 {@code null}。 */
    private volatile Long overflowedAtNanos;

    @Autowired
    ClosedSessions() {
        this(System::nanoTime);
    }

    ClosedSessions(LongSupplier nanoTime) {
        this.nanoTime = nanoTime;
    }

    synchronized void add(String tokenDigest) {
        long now = nanoTime.getAsLong();
        closedAtNanos.values().removeIf(closedAt -> !isRetained(closedAt, now));
        if (closedAtNanos.size() < MAX_ENTRIES) {
            closedAtNanos.put(tokenDigest, now);
            return;
        }
        if (!isRetained(overflowedAtNanos, now)) {
            log.warn("too many sessions closed recently, bypassing session cache for {}", RETENTION);
        }
        overflowedAtNanos = now;
    }

    /** 该会话的缓存是否可以采信；不可采信时以数据库为准。 */
    boolean isCacheTrusted(String tokenDigest) {
        long now = nanoTime.getAsLong();
        return !isRetained(closedAtNanos.get(tokenDigest), now) && !isRetained(overflowedAtNanos, now);
    }

    int size() {
        return closedAtNanos.size();
    }

    private static boolean isRetained(Long recordedAtNanos, long now) {
        return recordedAtNanos != null && now - recordedAtNanos < RETENTION.toNanos();
    }
}
