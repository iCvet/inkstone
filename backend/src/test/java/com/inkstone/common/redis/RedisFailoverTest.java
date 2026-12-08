package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.lettuce.core.RedisCommandExecutionException;
import io.lettuce.core.RedisException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;

class RedisFailoverTest {

    interface Echo {
        String echo(String value);
    }

    private final AtomicLong nanos = new AtomicLong();
    private final RedisFailover failover = new RedisFailover(Duration.ofSeconds(5), nanos::get);

    /** 可切换故障的 Redis 替身，记录调用次数。 */
    static final class FlakyRedis implements Echo {
        Supplier<RuntimeException> failure;
        int calls;

        @Override
        public String echo(String value) {
            calls++;
            if (failure != null) {
                throw failure.get();
            }
            return "redis:" + value;
        }
    }

    @Test
    @DisplayName("architecture.md 3.9.4 连接失败时切到降级实现，重试间隔内不再访问 Redis，到期后恢复即切回")
    void switchesToFallbackAndBack() {
        FlakyRedis redis = new FlakyRedis();
        Echo echo = failover.wrap(Echo.class, redis, value -> "local:" + value);

        assertThat(echo.echo("a")).isEqualTo("redis:a");
        assertThat(failover.isDown()).isFalse();

        redis.failure = () -> new RedisConnectionFailureException("refused");
        assertThat(echo.echo("b")).isEqualTo("local:b");
        assertThat(failover.isDown()).isTrue();

        redis.failure = null;
        nanos.addAndGet(Duration.ofSeconds(4).toNanos());
        int callsBefore = redis.calls;
        assertThat(echo.echo("c")).isEqualTo("local:c");
        assertThat(redis.calls).isEqualTo(callsBefore);

        nanos.addAndGet(Duration.ofSeconds(1).toNanos());
        assertThat(echo.echo("d")).isEqualTo("redis:d");
        assertThat(failover.isDown()).isFalse();
    }

    @Test
    @DisplayName("命令超时（连接中断）同样降级；重试时仍失败则继续降级并顺延")
    void timeoutAlsoFailsOver() {
        FlakyRedis redis = new FlakyRedis();
        redis.failure = () -> new QueryTimeoutException("timeout");
        Echo echo = failover.wrap(Echo.class, redis, value -> "local:" + value);

        assertThat(echo.echo("a")).isEqualTo("local:a");
        nanos.addAndGet(Duration.ofSeconds(5).toNanos());
        assertThat(echo.echo("b")).isEqualTo("local:b");
        assertThat(redis.calls).isEqualTo(2);
        nanos.addAndGet(Duration.ofSeconds(1).toNanos());
        assertThat(echo.echo("c")).isEqualTo("local:c");
        assertThat(redis.calls).isEqualTo(2);
    }

    @Test
    @DisplayName("非连接类异常（编程错误）原样抛出，不降级")
    void propagatesOtherExceptions() {
        FlakyRedis redis = new FlakyRedis();
        redis.failure = () -> new IllegalArgumentException("bad");
        Echo echo = failover.wrap(Echo.class, redis, value -> "local:" + value);

        assertThatThrownBy(() -> echo.echo("a")).isInstanceOf(IllegalArgumentException.class);
        assertThat(failover.isDown()).isFalse();
    }

    @Test
    @DisplayName("CR-T-006 问题 2 Redis 返回的命令执行错误（Lua 错误、WRONGTYPE）原样抛出，不降级")
    void commandExecutionErrorsPropagate() {
        FlakyRedis redis = new FlakyRedis();
        redis.failure = () -> new RedisSystemException(
                "Error in execution", new RedisCommandExecutionException("WRONGTYPE Operation against a key"));
        Echo echo = failover.wrap(Echo.class, redis, value -> "local:" + value);

        assertThatThrownBy(() -> echo.echo("a"))
                .isInstanceOf(RedisSystemException.class)
                .hasRootCauseInstanceOf(RedisCommandExecutionException.class);
        assertThat(failover.isDown()).isFalse();
    }

    @Test
    @DisplayName("其他 RedisSystemException（如连接被关闭）按 Redis 不可用处理并降级")
    void connectionClosedFailsOver() {
        FlakyRedis redis = new FlakyRedis();
        redis.failure = () -> new RedisSystemException("closed", new RedisException("Connection closed"));
        Echo echo = failover.wrap(Echo.class, redis, value -> "local:" + value);

        assertThat(echo.echo("a")).isEqualTo("local:a");
        assertThat(failover.isDown()).isTrue();
    }
}
