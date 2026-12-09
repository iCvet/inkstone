package com.inkstone.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.net.ConnectException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.BackOffExecution;

/** RabbitMQ 连接恢复的退避与日志口径（architecture.md 6.3，tasks.md T-007 DoD）。 */
class AmqpConfigTest {

    private final AmqpConfig config = new AmqpConfig();
    private final Logger logger = (Logger) LoggerFactory.getLogger(RabbitConnectionRecovery.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private Level originalLevel;

    @BeforeEach
    void captureLogs() {
        originalLevel = logger.getLevel();
        logger.setLevel(Level.DEBUG);
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void releaseLogs() {
        logger.detachAppender(logs);
        logger.setLevel(originalLevel);
    }

    @Test
    @DisplayName("T-007 DoD 监听容器恢复退避为 5、10、20、40、60、60… 秒且永不 STOP")
    void listenerContainerBacksOffExponentiallyWithoutStopping() {
        SimpleMessageListenerContainer container = new SimpleMessageListenerContainer(new CachingConnectionFactory());
        config.listenerRecoveryBackOffCustomizer().configure(container);
        BackOff backOff = (BackOff) ReflectionTestUtils.getField(container, "recoveryBackOff");

        BackOffExecution execution = backOff.start();
        List<Long> intervals = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            intervals.add(execution.nextBackOff());
        }

        assertThat(intervals.subList(0, 7))
                .containsExactly(5_000L, 10_000L, 20_000L, 40_000L, 60_000L, 60_000L, 60_000L);
        assertThat(intervals)
                .doesNotContain(BackOffExecution.STOP)
                .allSatisfy(interval -> assertThat(interval).isBetween(5_000L, 60_000L));
    }

    @Test
    @DisplayName("T-007 DoD 连接不可用时只在退避到期后再试：间隔 5、10、20、40、60、60… 秒且永不停止；只记 1 条 WARN，恢复记 1 条 INFO")
    void connectionAttemptsBackOffAndLogOnce() {
        AtomicLong nanos = new AtomicLong(0);
        RabbitConnectionRecovery recovery = new RabbitConnectionRecovery(AmqpConfig.recoveryBackOff(), nanos::get);
        assertThat(recovery.attemptAllowed()).isTrue();

        // 每秒检查一次（投递器周期），记录实际放行尝试之间的间隔
        List<Long> gapsSeconds = new ArrayList<>();
        recovery.failed(new ConnectException("Connection refused"));
        long lastAttempt = 0;
        for (long second = 1; second <= 3600; second++) {
            nanos.set(TimeUnit.SECONDS.toNanos(second));
            if (recovery.attemptAllowed()) {
                gapsSeconds.add(second - lastAttempt);
                lastAttempt = second;
                recovery.failed(new ConnectException("Connection refused"));
            }
        }

        assertThat(gapsSeconds.subList(0, 7)).containsExactly(5L, 10L, 20L, 40L, 60L, 60L, 60L);
        assertThat(gapsSeconds)
                .hasSizeGreaterThan(55)
                .allSatisfy(gap -> assertThat(gap).isBetween(5L, 60L));
        assertThat(recovery.isDown()).isTrue();
        assertThat(count(Level.WARN)).isEqualTo(1);
        assertThat(count(Level.ERROR)).isZero();

        recovery.succeeded();
        recovery.succeeded();
        assertThat(recovery.isDown()).isFalse();
        assertThat(recovery.attemptAllowed()).isTrue();
        assertThat(count(Level.INFO)).isEqualTo(1);

        // 再次故障：重新记 1 条 WARN，退避从 5 秒开始
        recovery.failed(new ConnectException("Connection refused"));
        nanos.addAndGet(TimeUnit.SECONDS.toNanos(4));
        assertThat(recovery.attemptAllowed()).isFalse();
        nanos.addAndGet(TimeUnit.SECONDS.toNanos(1));
        assertThat(recovery.attemptAllowed()).isTrue();
        assertThat(count(Level.WARN)).isEqualTo(2);
    }

    private long count(Level level) {
        return logs.list.stream().filter(e -> e.getLevel() == level).count();
    }
}
