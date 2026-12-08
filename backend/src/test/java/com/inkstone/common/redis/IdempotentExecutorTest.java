package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class IdempotentExecutorTest {

    private static final IdempotencyKey KEY = new IdempotencyKey("0F8E7A1C-2B3D-4E5F-8A9B-0C1D2E3F4A5B");
    private static final String REDIS_KEY = "ink:test:idem:buyer:7:0f8e7a1c-2b3d-4e5f-8a9b-0c1d2e3f4a5b";

    record PayResult(String payNo, BigDecimal amount) {}

    /** 与 Redis 实现同语义的内存替身。 */
    static final class MapStore implements IdempotencyStore {
        final Map<String, String> values = new HashMap<>();

        @Override
        public Claim claim(String key) {
            String value = values.putIfAbsent(key, "P");
            if (value == null) {
                return Claim.acquired();
            }
            return value.startsWith("D") ? Claim.completed(value.substring(1)) : Claim.inProgress();
        }

        @Override
        public void complete(String key, String resultJson) {
            values.computeIfPresent(key, (k, v) -> "D" + resultJson);
        }

        @Override
        public void release(String key) {
            values.remove(key);
        }
    }

    private final MapStore store = new MapStore();
    private final IdempotentExecutor executor = new IdempotentExecutor(
            store, new RedisKeys("test"), JsonMapper.builder().build());
    private final AtomicInteger executions = new AtomicInteger();

    private PayResult pay() {
        executions.incrementAndGet();
        return new PayResult("ZF2026112114353901", new BigDecimal("6800.00"));
    }

    @Test
    @DisplayName("api.md 1.8 同键返回首次结果，不再执行；键按端 + 账号隔离，统一小写")
    void replaysFirstResult() {
        PayResult first = executor.execute("buyer", 7, KEY, PayResult.class, this::pay);
        PayResult second = executor.execute("buyer", 7, KEY, PayResult.class, this::pay);

        assertThat(second).isEqualTo(first);
        assertThat(executions).hasValue(1);
        assertThat(store.values).containsOnlyKeys(REDIS_KEY);

        executor.execute("buyer", 8, KEY, PayResult.class, this::pay);
        assertThat(executions).hasValue(2);
    }

    @Test
    @DisplayName("api.md 1.8 同键首个请求未完成 → 40902，不执行")
    void inProgressIsRejected() {
        store.values.put(REDIS_KEY, "P");

        assertThatThrownBy(() -> executor.execute("buyer", 7, KEY, PayResult.class, this::pay))
                .isInstanceOfSatisfying(
                        BizException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.REQUEST_IN_PROGRESS));
        assertThat(executions).hasValue(0);
    }

    @Test
    @DisplayName("api.md 1.8 业务校验失败删除占位、不缓存错误结果，同键再次提交重新执行")
    void failureReleasesPlaceholder() {
        BizException rejected = BizException.of(ErrorCode.NOT_FOUND);
        assertThatThrownBy(() -> executor.execute("buyer", 7, KEY, PayResult.class, () -> {
                    throw rejected;
                }))
                .isSameAs(rejected);
        assertThat(store.values).isEmpty();

        assertThat(executor.execute("buyer", 7, KEY, PayResult.class, this::pay))
                .isNotNull();
        assertThat(executions).hasValue(1);
    }

    @Test
    @DisplayName("api.md 1.8 Redis 不可用时跳过幂等键检查，每次都执行（由业务约束兜底）")
    void skipsWhenRedisUnavailable() {
        IdempotentExecutor degraded = new IdempotentExecutor(
                new SkippingIdempotencyStore(),
                new RedisKeys("test"),
                JsonMapper.builder().build());

        degraded.execute("buyer", 7, KEY, PayResult.class, this::pay);
        degraded.execute("buyer", 7, KEY, PayResult.class, this::pay);

        assertThat(executions).hasValue(2);
    }

    @Test
    @DisplayName("api.md 1.8 请求头缺失 → 40001 REQUIRED，不是 UUID → 40001 INVALID，field = Idempotency-Key")
    void parsesHeader() {
        assertThat(IdempotencyKey.parse("0F8E7A1C-2B3D-4E5F-8A9B-0C1D2E3F4A5B").value())
                .isEqualTo("0f8e7a1c-2b3d-4e5f-8a9b-0c1d2e3f4a5b");
        assertFieldError(null, FieldErrorItem.REQUIRED);
        assertFieldError("  ", FieldErrorItem.REQUIRED);
        assertFieldError("not-a-uuid", FieldErrorItem.INVALID);
        assertFieldError("0f8e7a1c2b3d4e5f8a9b0c1d2e3f4a5b", FieldErrorItem.INVALID);
        assertThatThrownBy(() -> new IdempotencyKey("x")).isInstanceOf(IllegalArgumentException.class);
        assertThat(IdempotencyStore.TTL).isEqualTo(Duration.ofMinutes(10));
    }

    private static void assertFieldError(String header, String code) {
        assertThatThrownBy(() -> IdempotencyKey.parse(header)).isInstanceOfSatisfying(BizException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID);
            assertThat(e.getFieldErrors()).singleElement().satisfies(item -> {
                assertThat(item.field()).isEqualTo(IdempotencyKey.HEADER);
                assertThat(item.code()).isEqualTo(code);
            });
        });
    }
}
