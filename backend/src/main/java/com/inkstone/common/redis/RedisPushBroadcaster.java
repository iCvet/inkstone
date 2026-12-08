package com.inkstone.common.redis;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * {@link PushBroadcaster} 的 Redis 实现：发布走 Redis；订阅登记到本地分发器，并让监听容器把该频道的消息交给它（容器自行处理断线
 * 重订阅），订阅本身不因 Redis 不可用而失败。Redis 不可用期间由故障切换改用本地分发器直接投递。
 */
public class RedisPushBroadcaster implements PushBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(RedisPushBroadcaster.class);

    private final StringRedisTemplate redis;
    private final RedisMessageListenerContainer container;
    private final LocalPushBroadcaster local;

    public RedisPushBroadcaster(
            StringRedisTemplate redis, RedisMessageListenerContainer container, LocalPushBroadcaster local) {
        this.redis = redis;
        this.container = container;
        this.local = local;
    }

    @Override
    public void publish(String channel, String message) {
        redis.convertAndSend(channel, message);
    }

    @Override
    public synchronized void subscribe(String channel, Consumer<String> listener) {
        boolean first = !local.hasSubscribers(channel);
        local.subscribe(channel, listener);
        if (!first) {
            return;
        }
        try {
            container.addMessageListener(
                    (message, pattern) -> local.publish(channel, new String(message.getBody(), StandardCharsets.UTF_8)),
                    new ChannelTopic(channel));
        } catch (RuntimeException e) {
            // 本地订阅已生效；容器在 Redis 恢复后按已登记的监听重新订阅
            log.warn(
                    "redis subscribe to {} failed, local delivery only until redis recovers: {}",
                    channel,
                    e.toString());
        }
    }
}
