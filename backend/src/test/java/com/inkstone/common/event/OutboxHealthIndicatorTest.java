package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.config.NonCriticalHealthIndicator;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.dao.QueryTimeoutException;

class OutboxHealthIndicatorTest {

    private final OutboxEventStore store = mock(OutboxEventStore.class);
    private final OutboxHealthIndicator indicator = new OutboxHealthIndicator(store);
    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void captureLogs() {
        logs.start();
        root.addAppender(logs);
    }

    @AfterEach
    void releaseLogs() {
        root.detachAppender(logs);
    }

    @Test
    @DisplayName("CR-T-007 问题 1 积压查询失败：health() 不抛、非 UP、只带 error（无堆栈）、包装后 DEGRADED，不记 WARN / ERROR")
    void queryFailureReportsDegradedWithoutThrowingOrLogging() {
        when(store.backlog()).thenThrow(new QueryTimeoutException("Lock wait timeout exceeded"));

        Health health = indicator.health();
        Health wrapped = new NonCriticalHealthIndicator(indicator).health();

        assertThat(health.getStatus()).isNotEqualTo(Status.UP);
        assertThat(health.getDetails())
                .containsOnlyKeys("error")
                .containsEntry("error", "org.springframework.dao.QueryTimeoutException: Lock wait timeout exceeded");
        assertThat(wrapped.getStatus()).isEqualTo(NonCriticalHealthIndicator.DEGRADED);
        assertThat(wrapped.getDetails()).containsOnlyKeys("error");
        assertThat(logs.list).noneMatch(e -> e.getLevel().isGreaterOrEqual(Level.WARN));
    }

    @Test
    @DisplayName("architecture.md 6.3 oldest_pending_at 精确到秒：整分钟也输出秒")
    void oldestPendingAtAlwaysHasSeconds() {
        when(store.backlog()).thenReturn(new OutboxEventStore.Backlog(1, LocalDateTime.parse("2026-12-08T10:15:00")));

        assertThat(indicator.health().getDetails()).containsEntry("oldest_pending_at", "2026-12-08T10:15:00+08:00");
    }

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
