package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.support.ContainerImages;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * 推送订阅的恢复路径（CR-T-006 问题 1，NFR-013）：Redis 不可用（容器暂停）且已处于降级状态时订阅频道，Redis 恢复后经 Redis
 * 发布的消息本实例订阅者仍能收到。用独立容器，暂停 / 恢复不改变端口，连接工厂无需重建。
 */
class PushRecoveryIT {

    private final GenericContainer<?> container =
            new GenericContainer<>(DockerImageName.parse(ContainerImages.REDIS)).withExposedPorts(6379);
    private LettuceConnectionFactory connectionFactory;
    private RedisMessageListenerContainer listenerContainer;
    private PushBroadcaster push;

    @AfterEach
    void cleanUp() throws Exception {
        if (push instanceof AutoCloseable closeable) {
            closeable.close();
        }
        if (listenerContainer != null) {
            listenerContainer.destroy();
        }
        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
        container.stop();
    }

    @Test
    @DisplayName("CR-T-006 问题 1 降级时订阅 → Redis 恢复 → 经 Redis 发布 → 本实例订阅者收到")
    void subscriptionDuringOutageReceivesAfterRecovery() throws Exception {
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
        RedisFailover failover = config.redisFailover(Duration.ofMillis(500));
        KeyValueCache cache = config.keyValueCache(failover, redis);
        listenerContainer = config.redisMessageListenerContainer(connectionFactory);
        listenerContainer.afterPropertiesSet();
        listenerContainer.start();
        push = config.pushBroadcaster(failover, redis, listenerContainer);
        String channel = new RedisKeys("test").key("ws", "push");

        container
                .getDockerClient()
                .pauseContainerCmd(container.getContainerId())
                .exec();
        assertThat(cache.get("ink:test:any")).isEmpty();
        assertThat(failover.isDown()).isTrue();

        List<String> received = new CopyOnWriteArrayList<>();
        push.subscribe(channel, received::add);

        container
                .getDockerClient()
                .unpauseContainerCmd(container.getContainerId())
                .exec();
        long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (received.isEmpty() && System.nanoTime() < deadline) {
            try {
                redis.convertAndSend(channel, "after-recovery");
            } catch (RuntimeException e) {
                // 连接尚在恢复，下一轮重试
            }
            Thread.sleep(200);
        }
        assertThat(received).contains("after-recovery");

        // 恢复后的发布经 Redis：只投一次，不再走本地直投
        received.clear();
        Thread.sleep(600);
        push.publish(channel, "via-publish");
        long until = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (received.isEmpty() && System.nanoTime() < until) {
            Thread.sleep(100);
        }
        Thread.sleep(300);
        assertThat(received).containsExactly("via-publish");
        assertThat(failover.isDown()).isFalse();
    }
}
