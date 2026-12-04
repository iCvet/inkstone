package com.inkstone.architecture.fixture.violation.trade.service;

import org.springframework.data.redis.core.StringRedisTemplate;

/** 违规（Redis / RabbitMQ 入口）：业务代码直接注入 StringRedisTemplate。 */
public class ServiceUsingRedisTemplate {
    StringRedisTemplate redisTemplate;
}
