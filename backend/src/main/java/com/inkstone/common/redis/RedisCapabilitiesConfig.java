package com.inkstone.common.redis;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import tools.jackson.databind.json.JsonMapper;

/**
 * 注册 {@code common/redis} 的各项能力（architecture.md 3.9.4）：每项能力是「Redis 实现 + 进程内降级实现」经 {@link RedisFailover}
 * 组成的代理（推送只有发布经切换，订阅始终登记到 Redis 监听容器，见 {@link FailoverPushBroadcaster}），业务代码只注入接口。
 *
 * <p>技术配置：{@code inkstone.redis.fallback.retry-interval}（降级后多久再试 Redis，缺省 5 秒）、
 * {@code inkstone.redis.fallback.instance-count}（实例数，进程内限流门限按它折算，缺省 1）。
 */
@Configuration(proxyBeanMethods = false)
public class RedisCapabilitiesConfig {

    @Bean
    public RedisKeys redisKeys(Environment environment) {
        return RedisKeys.fromEnvironment(environment);
    }

    @Bean
    public RedisFailover redisFailover(@Value("${inkstone.redis.fallback.retry-interval:5s}") Duration retryInterval) {
        return new RedisFailover(retryInterval);
    }

    @Bean
    public RateLimiter rateLimiter(
            RedisFailover failover,
            StringRedisTemplate redis,
            @Value("${inkstone.redis.fallback.instance-count:1}") int instanceCount) {
        return failover.wrap(RateLimiter.class, new RedisRateLimiter(redis), new LocalRateLimiter(instanceCount));
    }

    @Bean
    public IdempotencyStore idempotencyStore(RedisFailover failover, StringRedisTemplate redis) {
        return failover.wrap(IdempotencyStore.class, new RedisIdempotencyStore(redis), new SkippingIdempotencyStore());
    }

    @Bean
    public IdempotentExecutor idempotentExecutor(
            IdempotencyStore idempotencyStore, RedisKeys redisKeys, JsonMapper jsonMapper) {
        return new IdempotentExecutor(idempotencyStore, redisKeys, jsonMapper);
    }

    @Bean
    public SequenceCounter sequenceCounter(RedisFailover failover, StringRedisTemplate redis) {
        return failover.wrap(SequenceCounter.class, new RedisSequenceCounter(redis), new LocalSequenceCounter());
    }

    @Bean
    public KeyValueCache keyValueCache(RedisFailover failover, StringRedisTemplate redis) {
        return failover.wrap(KeyValueCache.class, new RedisKeyValueCache(redis), new NoopKeyValueCache());
    }

    @Bean
    public SessionCache sessionCache(KeyValueCache keyValueCache, RedisKeys redisKeys) {
        return new SessionCache(keyValueCache, redisKeys);
    }

    @Bean
    public PresenceRegistry presenceRegistry(RedisFailover failover, StringRedisTemplate redis) {
        return failover.wrap(PresenceRegistry.class, new RedisPresenceRegistry(redis), new LocalPresenceRegistry());
    }

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(RedisConnectionFactory connectionFactory) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        return container;
    }

    @Bean
    public PushBroadcaster pushBroadcaster(
            RedisFailover failover, StringRedisTemplate redis, RedisMessageListenerContainer container) {
        LocalPushBroadcaster local = new LocalPushBroadcaster();
        return new FailoverPushBroadcaster(
                failover, new RedisPushBroadcaster(redis, container, local, failover.retryInterval()), local);
    }
}
