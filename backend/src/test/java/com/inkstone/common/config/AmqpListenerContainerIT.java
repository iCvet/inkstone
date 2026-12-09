package com.inkstone.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.event.EventTopology;
import com.inkstone.support.IntegrationTestBase;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerEndpoint;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.BackOffExecution;

/**
 * 监听容器恢复退避在真实 Spring 上下文中生效（CR-T-007 问题 4、coding-standards 7.3-9）：取 Spring Boot 自动配置的
 * {@code rabbitListenerContainerFactory}，经它创建的容器（即 {@code @RabbitListener} 将得到的容器）恢复退避为 5、10、20、40、60… 秒。
 * 若有人再声明一个 {@code ContainerCustomizer<SimpleMessageListenerContainer>}、自定义该工厂或改 {@code listener.type}，Boot 会静默不应用
 * {@link AmqpConfig} 的定制器，本测试失败。容器只创建、不启动，不消费任何消息。
 */
class AmqpListenerContainerIT extends IntegrationTestBase {

    @Autowired
    private SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory;

    @Test
    @DisplayName("CR-T-007 问题 4 Boot 自动配置的监听容器工厂创建的容器：恢复退避 5、10、20、40、60、60… 秒")
    void autoConfiguredFactoryAppliesRecoveryBackOff() {
        SimpleRabbitListenerEndpoint endpoint = new SimpleRabbitListenerEndpoint();
        endpoint.setId("it.recovery-backoff");
        endpoint.setQueueNames(EventTopology.NOTICE_QUEUE);
        endpoint.setMessageListener(message -> {});

        SimpleMessageListenerContainer container = rabbitListenerContainerFactory.createListenerContainer(endpoint);

        assertThat(container.isRunning()).isFalse();
        assertThat(intervals(container, 7))
                .containsExactly(5_000L, 10_000L, 20_000L, 40_000L, 60_000L, 60_000L, 60_000L);
    }

    private static List<Long> intervals(SimpleMessageListenerContainer container, int count) {
        BackOffExecution execution = ((BackOff) ReflectionTestUtils.getField(container, "recoveryBackOff")).start();
        List<Long> intervals = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            intervals.add(execution.nextBackOff());
        }
        return intervals;
    }
}
