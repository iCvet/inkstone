package com.inkstone.common.redis;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.data.redis.autoconfigure.ClientResourcesBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.ExponentialBackOff;
import tools.jackson.databind.json.JsonMapper;

/**
 * 注册 {@code common/redis} 的各项能力（architecture.md 3.9.4）：每项能力是「Redis 实现 + 进程内降级实现」经 {@link RedisFailover}
 * 组成的代理（推送只有发布经切换，订阅始终登记到 Redis 监听容器，见 {@link FailoverPushBroadcaster}），业务代码只注入接口。
 *
 * <p>技术配置：{@code inkstone.redis.fallback.retry-interval}（降级后多久再试 Redis，缺省 5 秒）、
 * {@code inkstone.redis.fallback.instance-count}（实例数，进程内限流门限按它折算，缺省 1）。
 *
 * <p>Lettuce 客户端资源与连接工厂沿用 Spring Boot 自动配置，这里只经 {@link ClientResourcesBuilderCustomizer} 定制重连退避。
 */
@Configuration(proxyBeanMethods = false)
public class RedisCapabilitiesConfig {

    @Bean
    public RedisKeys redisKeys(Environment environment) {
        return RedisKeys.fromEnvironment(environment);
    }

    /** 测试数据重置删除本环境 Redis 键（API-397，仅 test profile）。 */
    @Bean
    @Profile("test")
    public RedisEnvKeyCleaner redisEnvKeyCleaner(StringRedisTemplate redis, RedisKeys redisKeys) {
        return new RedisEnvKeyCleaner(redis, redisKeys);
    }

    /**
     * Lettuce 重连退避 5、10、20、40、60、60… 秒、永不停止（architecture.md 3.9.4、coding-standards 7.2-8）：应用到 Boot 自动配置的
     * {@code ClientResources}，业务连接与监听容器的订阅连接共用，一并生效。{@code ClientOptions.autoReconnect} 保持缺省 {@code true}；
     * {@code ConnectionWatchdog} 每次重连的 INFO / WARN 属第三方日志，不调低级别、不过滤，由退避压到每分钟至多 1 组（architecture.md
     * 6.3 登记例外）。代价：Redis 恢复后最长约 60 秒才重连，期间保持降级。
     */
    @Bean
    public ClientResourcesBuilderCustomizer lettuceReconnectBackoff() {
        return builder -> builder.reconnectDelay(new LettuceReconnectDelay());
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

    /**
     * 已建立的订阅在 Redis 中断后由容器按 {@link #recoveryBackOff()} 自行恢复（architecture.md 3.9.4 第 2 条）。容器恢复过程中每次
     * 失败记录的 ERROR 属第三方行为，不调低其日志级别、不过滤，由退避把频率压到每分钟至多 1 次（architecture.md 6.3）。
     */
    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(RedisConnectionFactory connectionFactory) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.setRecoveryBackoff(recoveryBackOff());
        return container;
    }

    /**
     * 监听容器的恢复退避：初始 5 秒、倍数 2、最大间隔 60 秒、不限次数与总时长（永不 {@code STOP}：退避一旦停止，本实例将永久收不到
     * 推送）。
     */
    static BackOff recoveryBackOff() {
        ExponentialBackOff backOff = new ExponentialBackOff(5_000, 2);
        backOff.setMaxInterval(60_000);
        backOff.setMaxElapsedTime(Long.MAX_VALUE);
        backOff.setMaxAttempts(Long.MAX_VALUE);
        return backOff;
    }

    @Bean
    public PushBroadcaster pushBroadcaster(
            RedisFailover failover, StringRedisTemplate redis, RedisMessageListenerContainer container) {
        LocalPushBroadcaster local = new LocalPushBroadcaster();
        return new FailoverPushBroadcaster(
                failover, new RedisPushBroadcaster(redis, container, local, failover.retryInterval()), local);
    }
}
