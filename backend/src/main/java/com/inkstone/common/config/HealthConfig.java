package com.inkstone.common.config;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.amqp.health.RabbitHealthIndicator;
import org.springframework.boot.data.redis.health.DataRedisHealthIndicator;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;

/**
 * 健康检查（architecture.md 6.3）：数据库为必需项（Boot 默认指标）；Redis、RabbitMQ 为信息项，
 * 不可用时显示 DEGRADED，整体仍为 UP（二者有降级路径，3.9.1）。Boot 自带的 redis / rabbit 指标在配置中关闭，
 * 由这里以同名包装后注册。
 */
@Configuration(proxyBeanMethods = false)
public class HealthConfig {

    @Bean
    public HealthIndicator redisHealthIndicator(RedisConnectionFactory redisConnectionFactory) {
        return new NonCriticalHealthIndicator(new DataRedisHealthIndicator(redisConnectionFactory));
    }

    @Bean
    public HealthIndicator rabbitHealthIndicator(RabbitTemplate rabbitTemplate) {
        return new NonCriticalHealthIndicator(new RabbitHealthIndicator(rabbitTemplate));
    }
}
