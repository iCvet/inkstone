package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.id.BizNoGenerator;
import com.inkstone.common.id.BizNoType;
import com.inkstone.common.time.BeijingTime;
import com.inkstone.support.ContainerImages;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.json.JsonMapper;

/**
 * Redis 停止时的降级（coding-standards 8.3-13、tasks.md T-006 DoD）：用独立的 Redis 容器（不影响其他集成测试共用的容器）按应用
 * 的装配方式组装各能力，先确认走 Redis，再停止容器，断言发号（并发不重复）、限流、幂等兜底、缓存、在线登记与推送都能工作。
 */
class RedisDownIT {

    private static GenericContainer<?> container;
    private static LettuceConnectionFactory connectionFactory;
    private static RedisMessageListenerContainer listenerContainer;

    private static RedisFailover failover;
    private static RateLimiter rateLimiter;
    private static IdempotentExecutor idempotentExecutor;
    private static BizNoGenerator bizNoGenerator;
    private static KeyValueCache cache;
    private static PresenceRegistry presence;
    private static PushBroadcaster push;
    private static final RedisKeys KEYS = new RedisKeys("test");

    @BeforeAll
    static void startRedisAndWireCapabilities() {
        container = new GenericContainer<>(DockerImageName.parse(ContainerImages.REDIS)).withExposedPorts(6379);
        container.start();
        connectionFactory = new LettuceConnectionFactory(
                new RedisStandaloneConfiguration(container.getHost(), container.getMappedPort(6379)),
                LettuceClientConfiguration.builder()
                        .commandTimeout(Duration.ofSeconds(1))
                        .build());
        connectionFactory.afterPropertiesSet();
        connectionFactory.start();
        StringRedisTemplate redis = new StringRedisTemplate(connectionFactory);

        RedisCapabilitiesConfig config = new RedisCapabilitiesConfig();
        failover = config.redisFailover(Duration.ofSeconds(30));
        rateLimiter = config.rateLimiter(failover, redis, 1);
        idempotentExecutor = config.idempotentExecutor(
                config.idempotencyStore(failover, redis),
                KEYS,
                JsonMapper.builder().build());
        bizNoGenerator = new BizNoGenerator(config.sequenceCounter(failover, redis), KEYS, BeijingTime.systemClock());
        cache = config.keyValueCache(failover, redis);
        presence = config.presenceRegistry(failover, redis);
        listenerContainer = config.redisMessageListenerContainer(connectionFactory);
        listenerContainer.afterPropertiesSet();
        listenerContainer.start();
        push = config.pushBroadcaster(failover, redis, listenerContainer);

        // 停止前确认走的是 Redis
        assertThat(bizNoGenerator.next(BizNoType.ORDER)).matches("\\d{16}");
        assertThat(redis.keys("ink:test:bizno:ORDER:*")).isNotEmpty();
        assertThat(failover.isDown()).isFalse();

        container.stop();
    }

    @AfterAll
    static void cleanUp() throws Exception {
        ((AutoCloseable) push).close();
        listenerContainer.destroy();
        connectionFactory.destroy();
    }

    @Test
    @DisplayName("coding-standards 8.3-13 Redis 停止：并发发号不重复、格式正确，切换到进程内计数")
    void bizNoUniqueUnderConcurrencyWhenRedisDown() throws Exception {
        int threads = 8;
        int perThread = 25;
        Set<String> numbers = ConcurrentHashMap.newKeySet();
        AtomicInteger total = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            for (int t = 0; t < threads; t++) {
                Callable<Void> task = () -> {
                    start.await();
                    for (int i = 0; i < perThread; i++) {
                        numbers.add(bizNoGenerator.next(BizNoType.PAYMENT));
                        total.incrementAndGet();
                    }
                    return null;
                };
                futures.add(pool.submit(task));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        }
        assertThat(total).hasValue(threads * perThread);
        assertThat(numbers).hasSize(threads * perThread).allMatch(no -> no.matches("ZF\\d{14}(0[1-9]|[1-9]\\d)"));
        assertThat(failover.isDown()).isTrue();
    }

    @Test
    @DisplayName("coding-standards 8.3-13 Redis 停止：限流降级为进程内计数，仍按门限放行 / 拒绝")
    void rateLimitFallsBackToLocal() {
        String key = KEYS.key("rl", "general", "203.0.113.77");
        assertThat(List.of(
                        rateLimiter.tryAcquire(key, 2, Duration.ofSeconds(60)),
                        rateLimiter.tryAcquire(key, 2, Duration.ofSeconds(60)),
                        rateLimiter.tryAcquire(key, 2, Duration.ofSeconds(60))))
                .containsExactly(true, true, false);
    }

    @Test
    @DisplayName("api.md 1.8 Redis 停止：跳过幂等键检查照常执行（由业务约束兜底），不报错")
    void idempotencySkippedWhenRedisDown() {
        IdempotencyKey key = new IdempotencyKey("0f8e7a1c-2b3d-4e5f-8a9b-0c1d2e3f4a5b");
        AtomicInteger executions = new AtomicInteger();
        idempotentExecutor.execute("buyer", 1, key, Integer.class, executions::incrementAndGet);
        idempotentExecutor.execute("buyer", 1, key, Integer.class, executions::incrementAndGet);
        assertThat(executions).hasValue(2);
    }

    @Test
    @DisplayName("architecture.md 3.9.1 Redis 停止：缓存总是未命中（直接查库），在线登记与推送退化为本实例")
    void cachePresenceAndPushFallBack() {
        String cacheKey = KEYS.key("system", "param", "P-01");
        cache.put(cacheKey, "30", Duration.ofSeconds(60));
        assertThat(cache.get(cacheKey)).isEmpty();

        String presenceKey = KEYS.key("cs", "presence", "9");
        presence.heartbeat(presenceKey, "c1", Duration.ofSeconds(60));
        assertThat(presence.isPresent(presenceKey)).isTrue();

        List<String> received = new ArrayList<>();
        String channel = KEYS.key("ws", "push");
        long start = System.nanoTime();
        push.subscribe(channel, received::add);
        // 监听容器在连接被拒绝时会在调用线程上无限重试，订阅必须不被它卡住（CR-T-006 问题 1）
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofMillis(500));
        push.publish(channel, "local-only");
        assertThat(received).containsExactly("local-only");
    }
}
