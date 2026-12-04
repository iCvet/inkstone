package com.inkstone.architecture.fixture.compliant.common.config;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;

/** 合规：common 是使用 Redis / RabbitMQ 模板的唯一入口。 */
public class AmqpInfraConfig {
    RabbitTemplate rabbitTemplate;
    StringRedisTemplate redisTemplate;
}
