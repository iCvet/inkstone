package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.config.NonCriticalHealthIndicator;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;

/** {@code redis} 健康指标与业务访问共用 {@link RedisFailover}（architecture.md 6.3、coding-standards 4.2 / 8.3-13）。 */
class RedisFailoverHealthIndicatorTest {

    interface Echo {
        String echo(String value);
    }

    private final AtomicLong nanos = new AtomicLong();
    private final RedisFailover failover = new RedisFailover(Duration.ofSeconds(5), nanos::get);
    private final RedisConnectionFactory connectionFactory = mock(RedisConnectionFactory.class);
    private final RedisConnection connection = mock(RedisConnection.class);
    private final RedisFailoverHealthIndicator raw = new RedisFailoverHealthIndicator(connectionFactory, failover);
    private final NonCriticalHealthIndicator wrapped = new NonCriticalHealthIndicator(raw);
    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void setUp() {
        logs.start();
        root.addAppender(logs);
        when(connectionFactory.getConnection()).thenReturn(connection);
    }

    @AfterEach
    void tearDown() {
        root.detachAppender(logs);
    }

    @Test
    @DisplayName("可用：PING 成功，UP")
    void upWhenPingSucceeds() {
        assertThat(raw.health().getStatus()).isEqualTo(Status.UP);
        verify(connection).ping();
        verify(connection).close();
    }

    @Test
    @DisplayName("8.3-13 PING 失败即进入降级（只 1 条 WARN，由 RedisFailover 记），DEGRADED + error；retry-interval 内反复检查不发命令（替身计数）、"
            + "不记日志；到期 PING 成功即切回（1 条 INFO）")
    void sharesFailoverStateAndRetryInterval() {
        doThrow(new RedisConnectionFailureException("Unable to connect to localhost:6379"))
                .when(connection)
                .ping();

        Health first = wrapped.health();
        for (int second = 1; second <= 4; second++) {
            nanos.set(Duration.ofSeconds(second).toNanos());
            Health later = wrapped.health();
            assertThat(later.getStatus()).isEqualTo(NonCriticalHealthIndicator.DEGRADED);
            assertThat(later.getDetails()).containsOnlyKeys("error");
        }

        assertThat(first.getStatus()).isEqualTo(NonCriticalHealthIndicator.DEGRADED);
        assertThat(first.getDetails())
                .containsOnlyKeys("error")
                .containsEntry(
                        "error",
                        "org.springframework.data.redis.RedisConnectionFailureException: Unable to connect to localhost:6379");
        verify(connectionFactory, times(1)).getConnection();
        assertThat(failover.isDown()).isTrue();
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.WARN).hasSize(1);
        assertThat(logs.list)
                .filteredOn(e -> e.getLevel().isGreaterOrEqual(Level.WARN))
                .allMatch(e -> e.getLoggerName().equals(RedisFailover.class.getName()));

        nanos.set(Duration.ofSeconds(5).toNanos());
        reset(connection);

        assertThat(wrapped.health().getStatus()).isEqualTo(Status.UP);
        verify(connectionFactory, times(2)).getConnection();
        assertThat(failover.isDown()).isFalse();
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.INFO).hasSize(1);
    }

    @Test
    @DisplayName("业务访问先进入降级：健康检查在 retry-interval 内直接报告不可用，不发命令")
    void businessFailureMakesHealthSkipRedis() {
        Echo echo = failover.wrap(
                Echo.class,
                value -> {
                    throw new RedisConnectionFailureException("refused");
                },
                value -> "local:" + value);
        assertThat(echo.echo("a")).isEqualTo("local:a");

        Health health = raw.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails())
                .containsEntry("error", "org.springframework.data.redis.RedisConnectionFailureException: refused");
        verify(connectionFactory, never()).getConnection();
    }

    @Test
    @DisplayName("coding-standards 4.2 意外异常不抛到健康端点，也不改变降级状态")
    void unexpectedExceptionIsNotThrown() {
        when(connectionFactory.getConnection()).thenThrow(new IllegalStateException("factory stopped"));

        Health health = wrapped.health();

        assertThat(health.getStatus()).isEqualTo(NonCriticalHealthIndicator.DEGRADED);
        assertThat(health.getDetails()).containsEntry("error", "java.lang.IllegalStateException: factory stopped");
        assertThat(failover.isDown()).isFalse();
        assertThat(logs.list).noneMatch(e -> e.getLevel().isGreaterOrEqual(Level.WARN));
    }
}
