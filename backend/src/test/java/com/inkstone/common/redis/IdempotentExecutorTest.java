package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class IdempotentExecutorTest {

    private static final IdempotencyKey KEY = new IdempotencyKey("0F8E7A1C-2B3D-4E5F-8A9B-0C1D2E3F4A5B");
    private static final String REDIS_KEY = "ink:test:idem:buyer:7:0f8e7a1c-2b3d-4e5f-8a9b-0c1d2e3f4a5b";

    record PayResult(String payNo, BigDecimal amount) {}

    /** 序列化时抛异常的结果（模拟编程错误）。 */
    record Unwritable(String value) {
        @Override
        public String value() {
            throw new IllegalStateException("cannot serialize");
        }
    }

    /** 与 Redis 实现同语义的内存替身：占位值 {@code P} + token，写结果 / 删除只作用于同一 token 的占位；记录各次删除传入的 token。 */
    static class MapStore implements IdempotencyStore {
        final Map<String, String> values = new HashMap<>();
        final List<String> claimedTokens = new ArrayList<>();
        final List<String> releasedTokens = new ArrayList<>();

        @Override
        public Claim claim(String key) {
            String token = "token-" + (claimedTokens.size() + 1);
            String value = values.putIfAbsent(key, "P" + token);
            if (value == null) {
                claimedTokens.add(token);
                return Claim.acquired(token);
            }
            return value.startsWith("D") ? Claim.completed(value.substring(1)) : Claim.inProgress();
        }

        @Override
        public void complete(String key, String token, String resultJson) {
            values.computeIfPresent(key, (k, v) -> v.equals("P" + token) ? "D" + resultJson : v);
        }

        @Override
        public void release(String key, String token) {
            releasedTokens.add(token);
            values.remove(key, "P" + token);
        }
    }

    /** 写结果（可选再加删除占位）时抛出的替身，模拟 Redis 命令执行错误等故障切换不吸收的异常。 */
    static final class FailingCompleteStore extends MapStore {
        final boolean releaseFails;

        FailingCompleteStore(boolean releaseFails) {
            this.releaseFails = releaseFails;
        }

        @Override
        public void complete(String key, String token, String resultJson) {
            throw new IllegalStateException("redis gone during complete");
        }

        @Override
        public void release(String key, String token) {
            if (releaseFails) {
                releasedTokens.add(token);
                throw new IllegalStateException("redis gone during release");
            }
            super.release(key, token);
        }
    }

    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final Logger executorLogger = (Logger) LoggerFactory.getLogger(IdempotentExecutor.class);

    @BeforeEach
    void attachAppender() {
        logs.start();
        executorLogger.addAppender(logs);
    }

    @AfterEach
    void detachAppender() {
        executorLogger.detachAppender(logs);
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
        store.values.put(REDIS_KEY, "Pfirst-request-token");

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
        assertThat(store.releasedTokens).containsExactly("token-1");

        assertThat(executor.execute("buyer", 7, KEY, PayResult.class, this::pay))
                .isNotNull();
        assertThat(executions).hasValue(1);
    }

    @Test
    @DisplayName("coding-standards 6-1 业务失败且删除占位抛异常：抛出的仍是原业务异常（错误码不变），只记 1 条 WARN，占位由 60 秒过期兜底")
    void failureWithReleaseErrorKeepsBusinessException() {
        FailingCompleteStore failing = new FailingCompleteStore(true);
        IdempotentExecutor executor = new IdempotentExecutor(
                failing, new RedisKeys("test"), JsonMapper.builder().build());
        BizException rejected = BizException.of(ErrorCode.NOT_FOUND);

        assertThatThrownBy(() -> executor.execute("buyer", 7, KEY, PayResult.class, () -> {
                    throw rejected;
                }))
                .isSameAs(rejected)
                .isInstanceOfSatisfying(
                        BizException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND));
        assertThat(failing.releasedTokens).containsExactly("token-1");
        assertThat(failing.values).containsEntry(REDIS_KEY, "Ptoken-1");
        assertThat(logs.list).singleElement().satisfies(event -> {
            assertThat(event.getLevel()).isEqualTo(Level.WARN);
            assertThat(event.getFormattedMessage()).contains(REDIS_KEY, "redis gone during release");
        });
    }

    @Test
    @DisplayName("api.md 1.8 业务成功但结果序列化失败：删除占位后原样抛出（全局异常处理 → 50000），同键再次提交重新执行")
    void serializationFailureReleasesPlaceholder() {
        assertThatThrownBy(() -> executor.execute("buyer", 7, KEY, Unwritable.class, () -> {
                    executions.incrementAndGet();
                    return new Unwritable("x");
                }))
                .isInstanceOf(JacksonException.class);
        assertThat(executions).hasValue(1);
        assertThat(store.values).isEmpty();
        assertThat(store.releasedTokens).containsExactly("token-1");

        executor.execute("buyer", 7, KEY, PayResult.class, this::pay);
        assertThat(executions).hasValue(2);
    }

    @Test
    @DisplayName("api.md 1.8 业务成功但写结果失败（Redis 中断）：照常返回业务结果，删除占位，记 1 条 WARN")
    void completeFailureStillReturnsResult() {
        FailingCompleteStore failing = new FailingCompleteStore(false);
        IdempotentExecutor executor = new IdempotentExecutor(
                failing, new RedisKeys("test"), JsonMapper.builder().build());

        PayResult result = executor.execute("buyer", 7, KEY, PayResult.class, this::pay);

        assertThat(result.payNo()).isEqualTo("ZF2026112114353901");
        assertThat(failing.values).isEmpty();
        assertThat(failing.releasedTokens).containsExactly("token-1");
        assertThat(logs.list).singleElement().satisfies(event -> {
            assertThat(event.getLevel()).isEqualTo(Level.WARN);
            assertThat(event.getFormattedMessage()).contains(REDIS_KEY, "redis gone during complete");
        });
    }

    @Test
    @DisplayName("api.md 1.8 写结果与删除占位都失败：照常返回业务结果，只记 WARN（占位由 60 秒过期兜底）")
    void releaseFailureOnlyWarns() {
        FailingCompleteStore failing = new FailingCompleteStore(true);
        IdempotentExecutor executor = new IdempotentExecutor(
                failing, new RedisKeys("test"), JsonMapper.builder().build());

        PayResult result = executor.execute("buyer", 7, KEY, PayResult.class, this::pay);

        assertThat(result).isNotNull();
        assertThat(executions).hasValue(1);
        assertThat(failing.values).containsEntry(REDIS_KEY, "Ptoken-1");
        assertThat(failing.releasedTokens).containsExactly("token-1");
        assertThat(logs.list)
                .isNotEmpty()
                .allSatisfy(event -> assertThat(event.getLevel()).isEqualTo(Level.WARN))
                .anySatisfy(event -> assertThat(event.getFormattedMessage()).contains("redis gone during release"));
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
        assertThat(IdempotencyStore.PLACEHOLDER_TTL).isEqualTo(Duration.ofSeconds(60));
        assertThat(IdempotencyStore.RESULT_TTL).isEqualTo(Duration.ofMinutes(10));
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
