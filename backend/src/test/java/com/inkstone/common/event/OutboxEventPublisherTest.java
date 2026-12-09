package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

class OutboxEventPublisherTest {

    private static final LocalDateTime NOW = LocalDateTime.parse("2026-11-21T14:35:12");

    private final OutboxEventStore store = mock(OutboxEventStore.class);
    private final OutboxRelay relay = mock(OutboxRelay.class);
    private final OutboxEventPublisher publisher = new OutboxEventPublisher(
            store,
            relay,
            JsonMapper.builder()
                    .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                    .build());

    record OrderPaidPayload(String orderNo, long buyerId) {}

    @AfterEach
    void clearTransaction() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    @DisplayName("coding-standards 7.3-1 不在事务内发布：抛出 IllegalStateException，不写事件")
    void rejectsPublishOutsideTransaction() {
        assertThatThrownBy(() -> publisher.publish(
                        EventType.ORDER_PAID, EventAggregateType.ORDER, 7, new OrderPaidPayload("2026112114351201", 3)))
                .isInstanceOf(IllegalStateException.class);
        verify(store, never()).insert(any());
    }

    @Test
    @DisplayName("architecture.md 3.9.2 事务内发布：插入待投递事件（事件 ID 为 UUID、下次尝试时刻 = 发生时刻、载荷 snake_case），提交后触发投递")
    void insertsPendingEventAndTriggersRelayAfterCommit() {
        when(store.now()).thenReturn(NOW);
        beginTransaction();

        publisher.publish(
                EventType.ORDER_PAID, EventAggregateType.ORDER, 7, new OrderPaidPayload("2026112114351201", 3));

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(store).insert(captor.capture());
        OutboxEvent event = captor.getValue();
        assertThat(event.getEventId()).matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
        assertThat(event.getEventType()).isEqualTo("order.paid");
        assertThat(event.getAggregateType()).isEqualTo("ORDER");
        assertThat(event.getAggregateId()).isEqualTo(7L);
        assertThat(event.getPayload()).isEqualTo("{\"order_no\":\"2026112114351201\",\"buyer_id\":3}");
        assertThat(event.getStatus()).isEqualTo(OutboxEvent.PENDING);
        assertThat(event.getAttemptCount()).isZero();
        assertThat(event.getOccurredAt()).isEqualTo(NOW);
        assertThat(event.getNextAttemptAt()).isEqualTo(NOW);
        verify(relay, never()).trigger();

        TransactionSynchronizationUtils.triggerAfterCommit();
        verify(relay).trigger();
    }

    @Test
    @DisplayName("coding-standards 8.3-12 事务回滚：不触发投递（事件行随事务回滚消失）")
    void doesNotTriggerRelayOnRollback() {
        when(store.now()).thenReturn(NOW);
        beginTransaction();

        publisher.publish(EventType.KB_CHUNKS_CREATED, EventAggregateType.KB_CHUNK, 9, new OrderPaidPayload("x", 1));
        TransactionSynchronizationUtils.triggerAfterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

        verify(relay, never()).trigger();
    }

    private static void beginTransaction() {
        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
    }
}
