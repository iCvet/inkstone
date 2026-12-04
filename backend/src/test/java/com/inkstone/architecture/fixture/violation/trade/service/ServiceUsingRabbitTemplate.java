package com.inkstone.architecture.fixture.violation.trade.service;

import org.springframework.amqp.rabbit.core.RabbitTemplate;

/** 违规（Redis / RabbitMQ 入口）：业务代码直接注入 RabbitTemplate。 */
public class ServiceUsingRabbitTemplate {
    RabbitTemplate rabbitTemplate;
}
