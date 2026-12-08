package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.Topic;

/** 订阅登记先探测后登记、日志口径与关闭后订阅（architecture.md 3.9.4，CR-T-006 问题 15、建议 18）。 */
class RedisPushBroadcasterTest {

    /** 只计数、不连接 Redis 的监听容器替身。 */
    static final class CountingContainer extends RedisMessageListenerContainer {
        final List<String> registered = new CopyOnWriteArrayList<>();

        @Override
        public void addMessageListener(MessageListener listener, Topic topic) {
            registered.add(((ChannelTopic) topic).getTopic());
        }
    }

    private final AtomicBoolean redisUp = new AtomicBoolean(false);
    private final AtomicInteger probes = new AtomicInteger();
    private final CountingContainer container = new CountingContainer();
    private final RedisPushBroadcaster push =
            new RedisPushBroadcaster(null, container, new LocalPushBroadcaster(), Duration.ofMillis(10), () -> {
                probes.incrementAndGet();
                if (!redisUp.get()) {
                    throw new IllegalStateException("redis down");
                }
            });

    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final Logger pushLogger = (Logger) LoggerFactory.getLogger(RedisPushBroadcaster.class);
    private Level previousLevel;

    @BeforeEach
    void attachAppender() {
        previousLevel = pushLogger.getLevel();
        pushLogger.setLevel(Level.DEBUG);
        logs.start();
        pushLogger.addAppender(logs);
    }

    @AfterEach
    void cleanUp() {
        push.close();
        pushLogger.detachAppender(logs);
        pushLogger.setLevel(previousLevel);
    }

    @Test
    @DisplayName("architecture.md 3.9.4 探测失败期间不调用 addMessageListener；恢复后恰好登记一次；整个故障只记 1 条 WARN、1 条 INFO")
    void probesBeforeRegistering() {
        List<String> received = new ArrayList<>();
        push.subscribe("ch-1", received::add);
        push.subscribe("ch-1", received::add);
        push.subscribe("ch-2", received::add);

        await(() -> probes.get() >= 10);
        assertThat(container.registered).isEmpty();

        redisUp.set(true);
        await(() -> container.registered.size() == 2);
        int probesAfterRecovery = probes.get();
        sleep(100);
        assertThat(container.registered).containsExactlyInAnyOrder("ch-1", "ch-2");
        assertThat(probes).as("no retries once all channels are registered").hasValue(probesAfterRecovery);

        assertThat(levels(Level.WARN)).hasSize(1);
        assertThat(levels(Level.INFO))
                .singleElement()
                .satisfies(event -> assertThat(event.getFormattedMessage()).contains("restored"));
        assertThat(levels(Level.ERROR)).isEmpty();
        assertThat(levels(Level.DEBUG)).hasSizeGreaterThanOrEqualTo(10);

        // 恢复后新频道直接登记，不再记 WARN / INFO
        push.subscribe("ch-3", received::add);
        await(() -> container.registered.size() == 3);
        assertThat(levels(Level.WARN)).hasSize(1);
        assertThat(levels(Level.INFO)).hasSize(1);
    }

    @Test
    @DisplayName("Redis 可用时订阅直接登记一次，不记 WARN / INFO")
    void registersImmediatelyWhenRedisIsUp() {
        redisUp.set(true);
        push.subscribe("ch-ok", message -> {});

        await(() -> container.registered.size() == 1);
        assertThat(levels(Level.WARN)).isEmpty();
        assertThat(levels(Level.INFO)).isEmpty();
    }

    @Test
    @DisplayName("CR-T-006 建议 18 close() 之后再订阅不抛异常，记 DEBUG，本地登记仍生效")
    void subscribeAfterCloseIsIgnored() {
        LocalPushBroadcaster local = new LocalPushBroadcaster();
        RedisPushBroadcaster closed = new RedisPushBroadcaster(null, container, local, Duration.ofMillis(10), () -> {});
        closed.close();

        List<String> received = new ArrayList<>();
        assertThatCode(() -> closed.subscribe("ch-late", received::add)).doesNotThrowAnyException();
        local.publish("ch-late", "hello");

        assertThat(received).containsExactly("hello");
        assertThat(container.registered).isEmpty();
        assertThat(levels(Level.DEBUG))
                .anySatisfy(event -> assertThat(event.getFormattedMessage()).contains("ch-late"));
    }

    private List<ILoggingEvent> levels(Level level) {
        return logs.list.stream().filter(event -> event.getLevel() == level).toList();
    }

    private static void await(BooleanSupplier condition) {
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (!condition.getAsBoolean()) {
            assertThat(System.nanoTime()).as("condition not met within 5s").isLessThan(deadline);
            sleep(5);
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
