package com.inkstone.common.event;

/**
 * 发布领域事件（ADR-015、coding-standards 7.3）：业务代码使用 RabbitMQ 的唯一入口。只是在当前事务内向 {@code sys_outbox_event}
 * 插入一行，事务回滚则事件不存在；提交后由投递器经 RabbitMQ 至少一次投递，消费者必须幂等。
 */
public interface EventPublisher {

    /**
     * 在当前事务内发布事件；没有事务时抛出 {@link IllegalStateException}。
     *
     * @param type 事件类型（database.md 5.19）
     * @param aggregateType 聚合类型
     * @param aggregateId 聚合 ID
     * @param payload 载荷：不可变 record，只放标识与渲染所需的少量快照（不放完整手机号、地址、令牌），按 snake_case 序列化
     */
    void publish(EventType type, EventAggregateType aggregateType, long aggregateId, Record payload);
}
