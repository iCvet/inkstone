package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.inkstone.support.IntegrationTestBase;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 事件类型目录守卫（coding-standards 8.3-12、database.md 4.51）：真实 MySQL 执行全部迁移后，{@link EventType} 与
 * {@link EventAggregateType} 的每个值都能插入 {@code sys_outbox_event}，防止代码目录与 CHECK 约束再次不一致（CR-T-007 问题 1）。
 * 插入在回滚的事务内完成（CHECK 在插入时校验），不留下会被投递器取走的行。
 */
class OutboxEventTypeCheckIT extends IntegrationTestBase {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @ParameterizedTest
    @EnumSource(EventType.class)
    @DisplayName("EventType 每个值都满足 ck_sys_outbox_event_event_type")
    void everyEventTypeIsAccepted(EventType type) {
        assertInsertable(type.code(), EventAggregateType.ORDER.name());
    }

    @ParameterizedTest
    @EnumSource(EventAggregateType.class)
    @DisplayName("EventAggregateType 每个值都满足 ck_sys_outbox_event_aggregate_type")
    void everyAggregateTypeIsAccepted(EventAggregateType aggregateType) {
        assertInsertable(EventType.ORDER_PAID.code(), aggregateType.name());
    }

    private void assertInsertable(String eventType, String aggregateType) {
        assertThatCode(() -> transactionTemplate.executeWithoutResult(tx -> {
                    LocalDateTime now = LocalDateTime.now().withNano(0);
                    int rows = jdbc.update(
                            "INSERT INTO sys_outbox_event (event_id, event_type, aggregate_type, aggregate_id, payload,"
                                    + " occurred_at, status, next_attempt_at) VALUES (?, ?, ?, 1, '{}', ?, 'PENDING', ?)",
                            UUID.randomUUID().toString(),
                            eventType,
                            aggregateType,
                            now,
                            now);
                    assertThat(rows).isEqualTo(1);
                    tx.setRollbackOnly();
                }))
                .doesNotThrowAnyException();
    }
}
