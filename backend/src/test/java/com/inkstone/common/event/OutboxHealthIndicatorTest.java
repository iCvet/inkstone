package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

class OutboxHealthIndicatorTest {

    private final OutboxEventStore store = mock(OutboxEventStore.class);
    private final OutboxHealthIndicator indicator = new OutboxHealthIndicator(store);

    @Test
    @DisplayName("architecture.md 6.3 健康详情：待投递积压数与最早事件时刻（北京时间 +08:00）")
    void reportsBacklog() {
        when(store.backlog()).thenReturn(new OutboxEventStore.Backlog(3, LocalDateTime.parse("2026-11-21T14:35:12")));

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails())
                .containsEntry("pending_count", 3L)
                .containsEntry("oldest_pending_at", "2026-11-21T14:35:12+08:00");
    }

    @Test
    @DisplayName("没有积压时只给数量 0")
    void reportsEmptyBacklog() {
        when(store.backlog()).thenReturn(new OutboxEventStore.Backlog(0, null));

        assertThat(indicator.health().getDetails())
                .containsOnlyKeys("pending_count")
                .containsEntry("pending_count", 0L);
    }
}
