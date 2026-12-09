package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

/** 事务外发表存取（TL-A06）。 */
class OutboxEventStoreTest {

    @Test
    @DisplayName("CR-T-007 R2-3 取批事务用 READ COMMITTED（REPEATABLE READ 的间隙锁会使多实例并发取批死锁），且不影响注入的公共事务模板")
    void leaseRunsInReadCommitted() {
        PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        TransactionTemplate shared = new TransactionTemplate(transactionManager);
        OutboxEventMapper mapper = mock(OutboxEventMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of());
        OutboxEventStore store = new OutboxEventStore(
                mapper, shared, Clock.fixed(Instant.parse("2026-12-08T02:00:00Z"), ZoneId.of("Asia/Shanghai")));

        assertThat(store.lease()).isEmpty();

        ArgumentCaptor<TransactionDefinition> definition = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactionManager).getTransaction(definition.capture());
        assertThat(definition.getValue().getIsolationLevel()).isEqualTo(TransactionDefinition.ISOLATION_READ_COMMITTED);
        assertThat(shared.getIsolationLevel()).isEqualTo(TransactionDefinition.ISOLATION_DEFAULT);
    }
}
