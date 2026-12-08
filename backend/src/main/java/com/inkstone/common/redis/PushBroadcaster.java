package com.inkstone.common.redis;

import java.util.function.Consumer;

/**
 * 跨实例广播（architecture.md 3.7、3.9.1：Redis Pub/Sub 频道如 {@code ink:{env}:ws:push}），最多一次、不持久。Redis 不可用时只投给
 * 本实例的订阅者（单实例部署无损失）。频道名由 {@link RedisKeys} 生成（Pub/Sub 频道不是键，不涉及过期）。
 */
public interface PushBroadcaster {

    /** 发布消息；所有实例（含本实例）上该频道的订阅者都会收到。 */
    void publish(String channel, String message);

    /** 订阅频道；回调在消息监听线程上执行，应尽快返回。 */
    void subscribe(String channel, Consumer<String> listener);
}
