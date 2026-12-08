package com.inkstone.common.redis;

import java.util.function.Consumer;

/**
 * {@link PushBroadcaster} 的组合：只有 {@link #publish} 经 {@link RedisFailover} 切换（Redis 不可用时只投本实例）；
 * {@link #subscribe} 始终交给 {@link RedisPushBroadcaster}——它先登记本地分发器，再把频道登记到监听容器，登记失败时自行定时重试
 * 直到 Redis 恢复。若订阅也走切换，降级窗口内的订阅只登记在本地，Redis 恢复后本实例将永久收不到
 * 经 Redis 发布的消息（CR-T-006 问题 1）。
 */
class FailoverPushBroadcaster implements PushBroadcaster, AutoCloseable {

    private final PushBroadcaster publisher;
    private final RedisPushBroadcaster subscriber;

    FailoverPushBroadcaster(RedisFailover failover, RedisPushBroadcaster redis, LocalPushBroadcaster local) {
        this.publisher = failover.wrap(PushBroadcaster.class, redis, local);
        this.subscriber = redis;
    }

    @Override
    public void publish(String channel, String message) {
        publisher.publish(channel, message);
    }

    @Override
    public void subscribe(String channel, Consumer<String> listener) {
        subscriber.subscribe(channel, listener);
    }

    /** 停止订阅重试线程（Spring 销毁 Bean 时推断调用）。 */
    @Override
    public void close() {
        subscriber.close();
    }
}
