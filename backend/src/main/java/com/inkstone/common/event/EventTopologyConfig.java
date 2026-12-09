package com.inkstone.common.event;

import java.util.ArrayList;
import java.util.List;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 应用启动时声明 RabbitMQ 拓扑（architecture.md 3.9.3，不手工创建）：交换机 {@code inkstone.events}（topic）按事件类型路由到各仲裁队列；
 * 超过 {@code delivery-limit} 的消息经 {@code inkstone.dlx} 进入 {@code <队列>.dlq}。Spring Boot 自动配置的 {@code RabbitAdmin}
 * 在每次建立连接时声明（RabbitMQ 启动晚于应用或重启后也会补上）。
 */
@Configuration(proxyBeanMethods = false)
public class EventTopologyConfig {

    @Bean
    public Declarables eventTopology() {
        List<Declarable> declarables = new ArrayList<>();
        TopicExchange exchange = ExchangeBuilder.topicExchange(EventTopology.EXCHANGE)
                .durable(true)
                .build();
        DirectExchange deadLetterExchange = ExchangeBuilder.directExchange(EventTopology.DEAD_LETTER_EXCHANGE)
                .durable(true)
                .build();
        declarables.add(exchange);
        declarables.add(deadLetterExchange);
        for (EventQueue eventQueue : EventQueue.values()) {
            String name = eventQueue.queueName();
            Queue queue = QueueBuilder.durable(name)
                    .quorum()
                    .deliveryLimit(eventQueue.deliveryLimit())
                    .deadLetterExchange(EventTopology.DEAD_LETTER_EXCHANGE)
                    .deadLetterRoutingKey(name)
                    .build();
            Queue deadLetterQueue = QueueBuilder.durable(EventTopology.deadLetterQueue(name))
                    .quorum()
                    .build();
            declarables.add(queue);
            declarables.add(deadLetterQueue);
            declarables.add(
                    BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with(name));
            for (EventType type : EventType.values()) {
                if (type.queue() == eventQueue) {
                    Binding binding = BindingBuilder.bind(queue).to(exchange).with(type.code());
                    declarables.add(binding);
                }
            }
        }
        return new Declarables(declarables);
    }
}
