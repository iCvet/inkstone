package com.inkstone.common.event;

import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 清空本虚拟主机中全部事件队列与死信队列的消息（API-397 第 6 步，仅 test profile；测试环境虚拟主机 {@code /inkstone-test}）。队列由
 * {@link EventTopologyConfig} 声明，RabbitMQ 不可用时抛出异常，由调用方作为该步骤失败处理。
 */
@Component
@Profile("test")
public class EventQueuePurger {

    private final AmqpAdmin amqpAdmin;

    public EventQueuePurger(AmqpAdmin amqpAdmin) {
        this.amqpAdmin = amqpAdmin;
    }

    /** 返回清除的消息数。 */
    public long purgeAll() {
        long purged = 0;
        for (EventQueue queue : EventQueue.values()) {
            purged += amqpAdmin.purgeQueue(queue.queueName());
            purged += amqpAdmin.purgeQueue(EventTopology.deadLetterQueue(queue.queueName()));
        }
        return purged;
    }
}
