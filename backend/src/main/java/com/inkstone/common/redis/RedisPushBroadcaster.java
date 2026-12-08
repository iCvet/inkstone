package com.inkstone.common.redis;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * {@link PushBroadcaster} 的 Redis 实现：发布走 Redis；订阅先登记到本地分发器（立即生效），再由专用后台线程把频道登记到监听容器，
 * 容器收到的消息交给本地分发器（architecture.md 3.9.4）。
 *
 * <p>登记放在后台线程（CR-T-006 问题 1 / 16）：监听容器在 Redis 不可用时的失败行为随版本不同（可能在调用线程上阻塞重试，也可能
 * 立即失败且不再重试），不能让订阅方（应用启动、WebSocket 建连）承担这个不确定性，因此由本类统一探测与重试。
 *
 * <p>待登记频道每次重试<b>先静默探测</b>（经同一连接工厂 {@code PING}，沿用连接的命令超时；失败只记 DEBUG），探测失败
 * <b>不调用</b> {@code addMessageListener}（否则容器每次都会记带堆栈的 ERROR），每隔 {@code retryInterval} 再试；探测成功才登记。
 * 同一次故障本类只在首次失败记 1 条 WARN、全部登记成功时记 1 条 INFO（问题 15）。不以 {@link RedisFailover#isDown()} 作为登记
 * 条件：没有请求经过故障切换时它不会刷新。已建立的订阅在 Redis 中断后由容器按其恢复退避自行恢复（见
 * {@link RedisCapabilitiesConfig}）。Redis 恢复后本实例即可收到经 Redis 发布的消息；期间发布由故障切换改用本地分发器直接投递。
 */
public class RedisPushBroadcaster implements PushBroadcaster, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(RedisPushBroadcaster.class);

    private final StringRedisTemplate redis;
    private final RedisMessageListenerContainer container;
    private final LocalPushBroadcaster local;
    private final long retryMillis;
    private final Runnable probe;
    private final Map<String, MessageListener> pending = new ConcurrentHashMap<>();
    private final AtomicBoolean retryScheduled = new AtomicBoolean();
    /** 本次故障是否已记过 WARN；只在后台线程上读写。 */
    private boolean failing;

    private final ScheduledExecutorService registrar = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "redis-push-subscribe");
        thread.setDaemon(true);
        return thread;
    });

    public RedisPushBroadcaster(
            StringRedisTemplate redis,
            RedisMessageListenerContainer container,
            LocalPushBroadcaster local,
            Duration retryInterval) {
        this(
                redis,
                container,
                local,
                retryInterval,
                () -> redis.execute((RedisCallback<String>) RedisConnection::ping));
    }

    /** {@code probe} 探测 Redis 是否可用，不可用时抛出异常。 */
    RedisPushBroadcaster(
            StringRedisTemplate redis,
            RedisMessageListenerContainer container,
            LocalPushBroadcaster local,
            Duration retryInterval,
            Runnable probe) {
        this.redis = redis;
        this.container = container;
        this.local = local;
        this.retryMillis = retryInterval.toMillis();
        this.probe = probe;
    }

    @Override
    public void publish(String channel, String message) {
        redis.convertAndSend(channel, message);
    }

    @Override
    public synchronized void subscribe(String channel, Consumer<String> listener) {
        boolean first = !local.hasSubscribers(channel);
        local.subscribe(channel, listener);
        if (first) {
            pending.put(
                    channel,
                    (message, pattern) ->
                            local.publish(channel, new String(message.getBody(), StandardCharsets.UTF_8)));
            try {
                registrar.execute(this::registerPending);
            } catch (RejectedExecutionException e) {
                // 已 close()（应用关闭期间仍有 WebSocket 建连）：本地登记已生效，不再登记到 Redis（CR-T-006 建议 18）
                log.debug("redis push subscriber closed, {} subscribed locally only", channel);
            }
        }
    }

    /** 只在后台线程上执行。 */
    private void registerPending() {
        if (pending.isEmpty()) {
            return;
        }
        if (!probeRedis()) {
            markFailing("probe failed");
            scheduleRetry();
            return;
        }
        boolean anyFailed = false;
        for (Map.Entry<String, MessageListener> entry : pending.entrySet()) {
            String channel = entry.getKey();
            try {
                container.addMessageListener(entry.getValue(), new ChannelTopic(channel));
                pending.remove(channel);
            } catch (RuntimeException e) {
                anyFailed = true;
                markFailing(e.toString());
            }
        }
        if (anyFailed) {
            scheduleRetry();
        } else if (failing) {
            failing = false;
            log.info("redis push subscriptions restored");
        }
    }

    private boolean probeRedis() {
        try {
            probe.run();
            return true;
        } catch (RuntimeException e) {
            log.debug("redis probe before subscribing failed: {}", e.toString());
            return false;
        }
    }

    private void markFailing(String cause) {
        if (!failing) {
            failing = true;
            log.warn(
                    "redis subscribe failed, local delivery only and retrying every {} ms until redis recovers: {}",
                    retryMillis,
                    cause);
        }
    }

    private void scheduleRetry() {
        if (retryScheduled.compareAndSet(false, true)) {
            registrar.schedule(
                    () -> {
                        retryScheduled.set(false);
                        registerPending();
                    },
                    retryMillis,
                    TimeUnit.MILLISECONDS);
        }
    }

    /**
     * 停止后台登记线程。须先于监听容器销毁：否则容器销毁时可能等待该线程持有的订阅锁。之后的 {@link #subscribe} 只在本地生效。
     */
    @Override
    public void close() {
        registrar.shutdownNow();
        try {
            if (!registrar.awaitTermination(5, TimeUnit.SECONDS)) {
                log.warn("redis push subscribe thread did not stop within 5s");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
