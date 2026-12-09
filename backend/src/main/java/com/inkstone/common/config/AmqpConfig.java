package com.inkstone.common.config;

import org.springframework.amqp.rabbit.config.ContainerCustomizer;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.ExponentialBackOff;

/**
 * RabbitMQ 连接恢复的公共配置（architecture.md 6.3，设计澄清 CR-T-006）：监听容器与应用侧连接尝试（{@link RabbitConnectionRecovery}）
 * 都按 {@link #recoveryBackOff()} 指数退避。引入消费的任务直接使用 Spring Boot 自动配置的监听容器工厂（{@code @RabbitListener}），
 * 本类的定制器会作用于它创建的每个容器。
 *
 * <p>不调低 {@code org.springframework.amqp} / {@code com.rabbitmq} 的日志级别、不过滤其日志：监听容器恢复过程中每次失败记录的
 * WARN 属第三方行为，按退避稳定在每分钟至多 1 次，作为 6.3 的登记例外。
 */
@Configuration(proxyBeanMethods = false)
public class AmqpConfig {

    /** 监听容器在连接中断后按退避重启消费者，永不停止（停止即本实例永久不再消费）。 */
    @Bean
    public ContainerCustomizer<SimpleMessageListenerContainer> listenerRecoveryBackOffCustomizer() {
        return container -> container.setRecoveryBackOff(recoveryBackOff());
    }

    @Bean
    public RabbitConnectionRecovery rabbitConnectionRecovery() {
        return new RabbitConnectionRecovery(recoveryBackOff());
    }

    /** 恢复退避：初始 5 秒、倍数 2、最大间隔 60 秒、不限次数与总时长（永不 {@code STOP}）。 */
    static BackOff recoveryBackOff() {
        ExponentialBackOff backOff = new ExponentialBackOff(5_000, 2);
        backOff.setMaxInterval(60_000);
        backOff.setMaxElapsedTime(Long.MAX_VALUE);
        backOff.setMaxAttempts(Long.MAX_VALUE);
        return backOff;
    }
}
