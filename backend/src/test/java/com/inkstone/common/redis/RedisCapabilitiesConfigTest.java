package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;

import io.lettuce.core.resource.ClientResources;
import io.lettuce.core.resource.Delay;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.BackOffExecution;

/** 监听容器恢复退避（architecture.md 3.9.4 第 2 条，CR-T-006 问题 15）与 Lettuce 重连退避（3.9.4、coding-standards 7.2-8）。 */
class RedisCapabilitiesConfigTest {

    @Test
    @DisplayName("architecture.md 3.9.4 监听容器恢复退避为 5、10、20、40、60、60… 秒且永不 STOP")
    void listenerContainerBacksOffExponentiallyWithoutStopping() {
        RedisMessageListenerContainer container =
                new RedisCapabilitiesConfig().redisMessageListenerContainer(new LettuceConnectionFactory());
        BackOff backOff = (BackOff) ReflectionTestUtils.getField(container, "backOff");

        BackOffExecution execution = backOff.start();
        List<Long> intervals = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            intervals.add(execution.nextBackOff());
        }

        assertThat(intervals.subList(0, 7))
                .containsExactly(5_000L, 10_000L, 20_000L, 40_000L, 60_000L, 60_000L, 60_000L);
        assertThat(intervals)
                .doesNotContain(BackOffExecution.STOP)
                .allSatisfy(interval -> assertThat(interval).isBetween(5_000L, 60_000L));
    }

    @Test
    @DisplayName("coding-standards 7.2-8 Lettuce 重连退避：前 6 次为 5、10、20、40、60、60 秒，第 100 次仍为 60 秒（永不停止）")
    void lettuceReconnectDelayBacksOffExponentiallyWithoutStopping() {
        Delay delay = new LettuceReconnectDelay();

        assertThat(LongStream.rangeClosed(1, 6).mapToObj(delay::createDelay).map(Duration::toSeconds))
                .containsExactly(5L, 10L, 20L, 40L, 60L, 60L);
        assertThat(delay.createDelay(100)).isEqualTo(Duration.ofSeconds(60));
        assertThat(delay.createDelay(Integer.MAX_VALUE)).isEqualTo(Duration.ofSeconds(60));
        assertThat(LongStream.rangeClosed(1, 1000).mapToObj(delay::createDelay))
                .isSortedAccordingTo(Duration::compareTo)
                .allSatisfy(d -> assertThat(d).isBetween(Duration.ofSeconds(5), Duration.ofSeconds(60)));
    }

    @Test
    @DisplayName("architecture.md 3.9.4 重连退避经 ClientResourcesBuilderCustomizer 作用于 ClientResources 构建器（不自建实例）")
    void customizerAppliesReconnectDelayToBuilder() {
        ClientResources.Builder builder = ClientResources.builder();
        new RedisCapabilitiesConfig().lettuceReconnectBackoff().customize(builder);
        ClientResources resources = builder.build();
        try {
            assertThat(resources.reconnectDelay()).isInstanceOf(LettuceReconnectDelay.class);
        } finally {
            resources.shutdown();
        }
    }
}
