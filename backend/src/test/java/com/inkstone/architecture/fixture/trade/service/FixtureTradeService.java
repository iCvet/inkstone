package com.inkstone.architecture.fixture.trade.service;

import java.util.Date;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;

/** 违规：直接使用 Redis / RabbitMQ 模板、金额用 double、使用 java.util.Date。 */
public class FixtureTradeService {
    StringRedisTemplate redisTemplate;
    RabbitTemplate rabbitTemplate;
    double payAmount;
    Date paidAt;
}
