package com.inkstone.common.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.config.RabbitConnectionRecovery.Access;
import java.net.ConnectException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

/** {@code rabbit} 健康指标与投递器共用故障状态与退避（architecture.md 6.3、coding-standards 4.2 / 8.3-13）。 */
class RabbitRecoveryHealthIndicatorTest {

    private final AtomicLong nanos = new AtomicLong();
    private final RabbitConnectionRecovery recovery =
            new RabbitConnectionRecovery(AmqpConfig.recoveryBackOff(), nanos::get);
    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final HealthIndicatorUnderTest indicators = new HealthIndicatorUnderTest();
    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void captureLogs() {
        logs.start();
        root.addAppender(logs);
    }

    @AfterEach
    void releaseLogs() {
        root.detachAppender(logs);
    }

    @Test
    @DisplayName("可用：读取服务端版本，UP + version")
    void reportsServerVersion() {
        when(rabbit.execute(any())).thenReturn("4.4.1");

        Health health = indicators.raw.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsOnlyKeys("version").containsEntry("version", "4.4.1");
    }

    @Test
    @DisplayName("8.3-13 探测失败：报告给连接恢复（只 1 条 WARN），包装后 DEGRADED；退避期内反复检查不再连接（替身计数）、不记日志")
    void failureEntersSharedBackoffAndLaterChecksDoNotConnect() {
        when(rabbit.execute(any())).thenThrow(new AmqpConnectException(new ConnectException("Connection refused")));

        Health first = indicators.wrapped.health();
        for (int second = 1; second <= 4; second++) {
            nanos.set(TimeUnit.SECONDS.toNanos(second));
            Health later = indicators.wrapped.health();
            assertThat(later.getStatus()).isEqualTo(NonCriticalHealthIndicator.DEGRADED);
            assertThat(later.getDetails()).containsOnlyKeys("error");
        }

        assertThat(first.getStatus()).isEqualTo(NonCriticalHealthIndicator.DEGRADED);
        assertThat(first.getDetails())
                .containsOnlyKeys("error")
                .hasEntrySatisfying("error", e -> assertThat((String) e).contains("Connection refused"));
        verify(rabbit, times(1)).execute(any());
        assertThat(recovery.isDown()).isTrue();
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.WARN).hasSize(1);
        assertThat(logs.list)
                .filteredOn(e -> e.getLevel().isGreaterOrEqual(Level.WARN))
                .allMatch(e -> e.getLoggerName().equals(RabbitConnectionRecovery.class.getName()));

        // 退避到期（5 秒）：再探测一次，成功即恢复（1 条 INFO），UP
        nanos.set(TimeUnit.SECONDS.toNanos(5));
        doReturn("4.4.1").when(rabbit).execute(any());

        assertThat(indicators.wrapped.health().getStatus()).isEqualTo(Status.UP);
        verify(rabbit, times(2)).execute(any());
        assertThat(recovery.isDown()).isFalse();
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.INFO).hasSize(1);
    }

    @Test
    @DisplayName("architecture.md 6.3 到期的恢复尝试已被投递器占用：健康检查按退避中处理，不连接")
    void attemptClaimedByRelayIsNotDuplicated() {
        recovery.failed(Access.AVAILABLE, new ConnectException("Connection refused"));
        nanos.set(TimeUnit.SECONDS.toNanos(5));
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.RECOVERY_ATTEMPT);

        Health health = indicators.raw.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("error", "java.net.ConnectException: Connection refused");
        verify(rabbit, never()).execute(any());
    }

    @Test
    @DisplayName("coding-standards 4.2 意外异常也不抛到健康端点，且释放占用的恢复尝试")
    void unexpectedExceptionIsNotThrown() {
        recovery.failed(Access.AVAILABLE, new ConnectException("Connection refused"));
        nanos.set(TimeUnit.SECONDS.toNanos(5));
        when(rabbit.execute(any())).thenThrow(new IllegalStateException("boom"));

        Health health = indicators.wrapped.health();

        assertThat(health.getStatus()).isEqualTo(NonCriticalHealthIndicator.DEGRADED);
        assertThat(health.getDetails()).containsEntry("error", "java.lang.IllegalStateException: boom");
        // 占用已释放：下一个间隔（10 秒）到期后可以再试
        nanos.addAndGet(TimeUnit.SECONDS.toNanos(10));
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.RECOVERY_ATTEMPT);
        assertThat(logs.list).noneMatch(e -> e.getLevel() == Level.ERROR);
    }

    @Test
    @DisplayName("CR-T-007 R2-4 探测抛 Error：照常抛出，但占用的恢复尝试已释放（finally 兜底），下一个间隔可以再试")
    void errorDuringProbeStillReleasesAttempt() {
        recovery.failed(Access.AVAILABLE, new ConnectException("Connection refused"));
        nanos.set(TimeUnit.SECONDS.toNanos(5));
        when(rabbit.execute(any())).thenThrow(new NoClassDefFoundError("com/rabbitmq/client/Missing"));

        assertThatThrownBy(indicators.raw::health).isInstanceOf(NoClassDefFoundError.class);

        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.DENIED);
        nanos.addAndGet(TimeUnit.SECONDS.toNanos(10));
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.RECOVERY_ATTEMPT);
    }

    private final class HealthIndicatorUnderTest {
        final RabbitRecoveryHealthIndicator raw = new RabbitRecoveryHealthIndicator(rabbit, recovery);
        final NonCriticalHealthIndicator wrapped = new NonCriticalHealthIndicator(raw);
    }
}
