package com.inkstone.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.config.RabbitConnectionRecovery.Access;
import java.net.ConnectException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.AVAILABLE);

        // 每秒检查一次（投递器周期），记录实际放行尝试之间的间隔
        List<Long> gapsSeconds = new ArrayList<>();
        recovery.failed(new ConnectException("Connection refused"));
        long lastAttempt = 0;
        for (long second = 1; second <= 3600; second++) {
            nanos.set(TimeUnit.SECONDS.toNanos(second));
            if (recovery.tryAcquireAttempt() == Access.RECOVERY_ATTEMPT) {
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
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.AVAILABLE);
        assertThat(count(Level.INFO)).isEqualTo(1);

        // 再次故障：重新记 1 条 WARN，退避从 5 秒开始
        recovery.failed(new ConnectException("Connection refused"));
        nanos.addAndGet(TimeUnit.SECONDS.toNanos(4));
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.DENIED);
        nanos.addAndGet(TimeUnit.SECONDS.toNanos(1));
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.RECOVERY_ATTEMPT);
        assertThat(count(Level.WARN)).isEqualTo(2);
    }

    @Test
    @DisplayName("architecture.md 6.3 到期的恢复尝试只能占用一次：并发请求只有一个占用成功，占用期间其他使用者按退避中处理，直到报告成败")
    void dueAttemptCanBeAcquiredOnlyOnce() throws Exception {
        AtomicLong nanos = new AtomicLong(0);
        RabbitConnectionRecovery recovery = new RabbitConnectionRecovery(AmqpConfig.recoveryBackOff(), nanos::get);
        recovery.failed(new ConnectException("Connection refused"));
        nanos.set(TimeUnit.SECONDS.toNanos(5));

        int contenders = 16;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(contenders);
        List<Future<Access>> results = new ArrayList<>();
        try {
            for (int i = 0; i < contenders; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return recovery.tryAcquireAttempt();
                }));
            }
            start.countDown();
            List<Access> accesses = new ArrayList<>();
            for (Future<Access> result : results) {
                accesses.add(result.get(10, TimeUnit.SECONDS));
            }
            assertThat(accesses).containsOnlyOnce(Access.RECOVERY_ATTEMPT);
            assertThat(accesses).filteredOn(a -> a == Access.DENIED).hasSize(contenders - 1);
        } finally {
            pool.shutdownNow();
        }

        // 占用期间即使过了很久也不放行第二个使用者
        nanos.addAndGet(TimeUnit.MINUTES.toNanos(10));
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.DENIED);

        // 报告失败释放占用，按下一个间隔（10 秒）再放行一次
        recovery.failed(new ConnectException("Connection refused"));
        nanos.addAndGet(TimeUnit.SECONDS.toNanos(9));
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.DENIED);
        nanos.addAndGet(TimeUnit.SECONDS.toNanos(1));
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.RECOVERY_ATTEMPT);
        assertThat(recovery.lastFailure()).isEqualTo("java.net.ConnectException: Connection refused");

        // 报告成功释放占用并恢复
        recovery.succeeded();
        assertThat(recovery.tryAcquireAttempt()).isEqualTo(Access.AVAILABLE);
        assertThat(recovery.lastFailure()).isNull();
    }

    private long count(Level level) {
        return logs.list.stream().filter(e -> e.getLevel() == level).count();
    }
}
