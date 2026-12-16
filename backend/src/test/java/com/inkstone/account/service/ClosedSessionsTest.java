package com.inkstone.account.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.redis.SessionCache;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClosedSessionsTest {

    /** 起点取溢出边缘：{@code System.nanoTime()} 只保证差值有意义。 */
    private final AtomicLong nanos = new AtomicLong(Long.MAX_VALUE - 1);

    private final ClosedSessions closedSessions = new ClosedSessions(nanos::get);

    @Test
    @DisplayName("保留时长内不采信该会话的缓存，只影响该会话；保留时长长于缓存可用期")
    void distrustsClosedSessionDuringRetention() {
        assertThat(ClosedSessions.RETENTION).isGreaterThan(SessionCache.TTL);
        assertThat(closedSessions.isCacheTrusted("a")).isTrue();
        closedSessions.add("a");
        advance(ClosedSessions.RETENTION.minusNanos(1));
        assertThat(closedSessions.isCacheTrusted("a")).isFalse();
        assertThat(closedSessions.isCacheTrusted("b")).isTrue();
        advance(Duration.ofNanos(1));
        assertThat(closedSessions.isCacheTrusted("a")).isTrue();
    }

    @Test
    @DisplayName("过期的记录在下次登记时清理")
    void removesExpiredEntries() {
        closedSessions.add("a");
        advance(ClosedSessions.RETENTION.dividedBy(2));
        closedSessions.add("b");
        assertThat(closedSessions.size()).isEqualTo(2);
        advance(ClosedSessions.RETENTION.dividedBy(2));
        closedSessions.add("c");
        assertThat(closedSessions.size()).isEqualTo(2);
        assertThat(closedSessions.isCacheTrusted("b")).isFalse();
    }

    @Test
    @DisplayName("条数达到上限：不再增长、不丢已有记录，一个保留时长内不采信任何会话缓存，之后恢复")
    void bypassesCacheWhenFull() {
        for (int i = 0; i < ClosedSessions.MAX_ENTRIES; i++) {
            closedSessions.add("s" + i);
        }
        assertThat(closedSessions.isCacheTrusted("other")).isTrue();

        closedSessions.add("overflow");
        assertThat(closedSessions.size()).isEqualTo(ClosedSessions.MAX_ENTRIES);
        assertThat(closedSessions.isCacheTrusted("overflow")).isFalse();
        assertThat(closedSessions.isCacheTrusted("s0")).isFalse();
        assertThat(closedSessions.isCacheTrusted("other")).isFalse();

        advance(ClosedSessions.RETENTION);
        assertThat(closedSessions.isCacheTrusted("other")).isTrue();
        closedSessions.add("next");
        assertThat(closedSessions.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("并发登记不丢失")
    void concurrentAddsAreAllRecorded() throws Exception {
        int threads = 8;
        int perThread = 200;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int t = 0; t < threads; t++) {
                String prefix = t + "-";
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        closedSessions.add(prefix + i);
                        assertThat(closedSessions.isCacheTrusted(prefix + i)).isFalse();
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        }
        assertThat(closedSessions.size()).isEqualTo(threads * perThread);
    }

    private void advance(Duration duration) {
        nanos.addAndGet(duration.toNanos());
    }
}
