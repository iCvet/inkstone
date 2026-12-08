package com.inkstone.common.redis;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * {@link PushBroadcaster} 的 Redis 实现：发布走 Redis；订阅先登记到本地分发器（立即生效），再由专用后台线程把频道登记到监听容器，
 * 容器收到的消息交给本地分发器。
 *
 * <p>登记放在后台线程（CR-T-006 问题 1）：Redis 拒绝连接时，监听容器会在<b>调用线程</b>上按恢复间隔无限重试直到 Redis 恢复，
 * 不能让订阅方（应用启动、WebSocket 建连）被卡住；命令超时类失败容器不会自行重试，由这里每隔 {@code retryInterval} 重新登记，
 * 直到成功。Redis 恢复后本实例即可收到经 Redis 发布的消息；期间发布由故障切换改用本地分发器直接投递。
 */
public class RedisPushBroadcaster implements PushBroadcaster, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(RedisPushBroadcaster.class);

    private final StringRedisTemplate redis;
    private final RedisMessageListenerContainer container;
    private final LocalPushBroadcaster local;
    private final long retryMillis;
    private final Map<String, MessageListener> pending = new ConcurrentHashMap<>();
    private final Set<String> failed = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean retryScheduled = new AtomicBoolean();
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
        this.redis = redis;
        this.container = container;
        this.local = local;
        this.retryMillis = retryInterval.toMillis();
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
            registrar.execute(this::registerPending);
        }
    }

    /** 只在后台线程上执行。 */
    private void registerPending() {
        boolean anyFailed = false;
        for (Map.Entry<String, MessageListener> entry : pending.entrySet()) {
            String channel = entry.getKey();
            try {
                container.addMessageListener(entry.getValue(), new ChannelTopic(channel));
                pending.remove(channel);
                if (failed.remove(channel)) {
                    log.info("redis subscribe to {} restored", channel);
                }
            } catch (RuntimeException e) {
                anyFailed = true;
                if (failed.add(channel)) {
                    log.warn(
                            "redis subscribe to {} failed, local delivery only and retrying until redis recovers: {}",
                            channel,
                            e.toString());
                }
            }
        }
        if (anyFailed && retryScheduled.compareAndSet(false, true)) {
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
     * 停止后台登记线程（中断容器在其上的恢复等待）。须先于监听容器销毁：否则容器销毁时会等待该线程持有的订阅锁。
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
