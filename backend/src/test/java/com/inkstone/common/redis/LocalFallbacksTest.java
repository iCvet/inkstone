package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 进程内降级实现（coding-standards 7.2-5、8.3-13）。 */
class LocalFallbacksTest {

    private final AtomicLong nanos = new AtomicLong(1_000_000_000L);

    private void advance(Duration duration) {
        nanos.addAndGet(duration.toNanos());
    }

    @Test
    @DisplayName("api.md 1.14 进程内滑动窗口：窗口内第 limit + 1 次拒绝，被拒绝的不计数，最早一次滑出窗口后放行")
    void localRateLimiterSlidesWindow() {
        LocalRateLimiter limiter = new LocalRateLimiter(1, nanos::get);
        Duration window = Duration.ofSeconds(60);

        assertThat(limiter.tryAcquire("k", 2, window)).isTrue();
        advance(Duration.ofSeconds(30));
        assertThat(limiter.tryAcquire("k", 2, window)).isTrue();
        assertThat(limiter.tryAcquire("k", 2, window)).isFalse();
        assertThat(limiter.tryAcquire("other", 2, window)).isTrue();

        advance(Duration.ofSeconds(30));
        assertThat(limiter.tryAcquire("k", 2, window)).isTrue();
        assertThat(limiter.tryAcquire("k", 2, window)).isFalse();
    }

    @Test
    @DisplayName("api.md 1.14 降级门限按实例数折算（向上取整）")
    void localRateLimiterDividesByInstances() {
        LocalRateLimiter limiter = new LocalRateLimiter(2, nanos::get);
        for (int i = 0; i < 3; i++) {
            assertThat(limiter.tryAcquire("k", 5, Duration.ofSeconds(60))).isTrue();
        }
        assertThat(limiter.tryAcquire("k", 5, Duration.ofSeconds(60))).isFalse();
        assertThatThrownBy(() -> new LocalRateLimiter(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> limiter.tryAcquire("k", 0, Duration.ofSeconds(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("进程内计数器：按键递增，过期后从 0 重新计")
    void localSequenceCounterExpires() {
        LocalSequenceCounter counter = new LocalSequenceCounter(nanos::get);
        assertThat(counter.incrementBy("a", 1, Duration.ofSeconds(5))).isEqualTo(1);
        assertThat(counter.incrementBy("a", 3, Duration.ofSeconds(5))).isEqualTo(4);
        assertThat(counter.incrementBy("b", 1, Duration.ofSeconds(5))).isEqualTo(1);
        advance(Duration.ofSeconds(5));
        assertThat(counter.incrementBy("a", 1, Duration.ofSeconds(5))).isEqualTo(1);
        assertThatThrownBy(() -> counter.incrementBy("a", 0, Duration.ofSeconds(5)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("architecture.md 3.7 进程内在线登记：心跳续期、关闭后宽限期内仍在线、过期后离线")
    void localPresence() {
        LocalPresenceRegistry registry = new LocalPresenceRegistry(nanos::get);
        Duration ttl = Duration.ofSeconds(60);

        assertThat(registry.isPresent("shop")).isFalse();
        registry.heartbeat("shop", "c1", ttl);
        registry.heartbeat("shop", "c2", ttl);
        registry.leave("shop", "c1", Duration.ZERO);
        assertThat(registry.isPresent("shop")).isTrue();

        registry.leave("shop", "c2", Duration.ofSeconds(30));
        advance(Duration.ofSeconds(29));
        assertThat(registry.isPresent("shop")).isTrue();
        advance(Duration.ofSeconds(1));
        assertThat(registry.isPresent("shop")).isFalse();

        registry.heartbeat("shop", "c3", ttl);
        advance(ttl);
        assertThat(registry.isPresent("shop")).isFalse();
    }

    @Test
    @DisplayName("Pub/Sub 降级：只投本实例订阅者，单个订阅者异常不影响其他订阅者")
    void localPush() {
        LocalPushBroadcaster broadcaster = new LocalPushBroadcaster();
        List<String> received = new ArrayList<>();
        broadcaster.subscribe("ch", message -> {
            throw new IllegalStateException("boom");
        });
        broadcaster.subscribe("ch", received::add);

        broadcaster.publish("ch", "hello");
        broadcaster.publish("other", "ignored");

        assertThat(received).containsExactly("hello");
        assertThat(broadcaster.hasSubscribers("ch")).isTrue();
        assertThat(broadcaster.hasSubscribers("other")).isFalse();
    }

    @Test
    @DisplayName("缓存降级为不缓存（直接查库）；幂等降级为跳过检查")
    void noopCacheAndSkippingIdempotency() {
        NoopKeyValueCache cache = new NoopKeyValueCache();
        cache.put("k", "v", Duration.ofSeconds(60));
        assertThat(cache.get("k")).isEmpty();
        cache.evict("k");

        SkippingIdempotencyStore store = new SkippingIdempotencyStore();
        assertThat(store.claim("k").state()).isEqualTo(IdempotencyStore.State.SKIPPED);
        store.complete("k", "any-token", "{}");
        store.release("k", "any-token");
        assertThat(store.claim("k").state()).isEqualTo(IdempotencyStore.State.SKIPPED);
    }
}
