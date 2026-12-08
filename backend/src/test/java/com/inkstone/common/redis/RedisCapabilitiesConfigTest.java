package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.BackOffExecution;

/** 监听容器恢复退避（architecture.md 3.9.4 第 2 条，CR-T-006 问题 15）。 */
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
}
