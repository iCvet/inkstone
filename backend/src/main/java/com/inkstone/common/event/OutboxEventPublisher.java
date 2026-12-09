package com.inkstone.common.event;

import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

/** {@link EventPublisher} 的事务外发表实现：事务内插入待投递事件，事务提交后立即触发一次投递（architecture.md 3.9.2）。 */
@Component
public class OutboxEventPublisher implements EventPublisher {

    private final OutboxEventStore store;
    private final OutboxRelay relay;
    private final JsonMapper jsonMapper;

    public OutboxEventPublisher(OutboxEventStore store, OutboxRelay relay, JsonMapper jsonMapper) {
        this.store = store;
        this.relay = relay;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void publish(EventType type, EventAggregateType aggregateType, long aggregateId, Record payload) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(aggregateType, "aggregateType");
        Objects.requireNonNull(payload, "payload");
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            // 不在事务内发布就无法保证「业务提交 ⇔ 事件存在」（ADR-015）
            throw new IllegalStateException("EventPublisher.publish must be called within a transaction");
        }
        store.insert(OutboxEvent.pending(
                UUID.randomUUID().toString(),
                type,
                aggregateType,
                aggregateId,
                jsonMapper.writeValueAsString(payload),
                store.now()));
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                relay.trigger();
            }
        });
    }
}
