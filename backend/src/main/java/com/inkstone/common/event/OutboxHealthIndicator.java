package com.inkstone.common.event;

import com.inkstone.common.time.BeijingTime;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

/**
 * 健康详情中的事务外发表积压（architecture.md 6.3「监控」组件 {@code outbox}）：待投递数量 {@code pending_count} 与最早事件时刻
 * {@code oldest_pending_at}（{@code +08:00}，没有积压时省略）。只展示积压，不按积压判定异常。
 *
 * <p>积压查询失败（数据库不可用、超时等）时不得把异常抛到健康端点（Spring Boot 的健康端点不捕获，抛出即整个端点 500 并记 ERROR）：
 * 返回 DOWN 并只带 {@code error} 明细（异常类名与消息，不含堆栈），自身至多记 DEBUG；经 {@code NonCriticalHealthIndicator} 包装后
 * 显示 DEGRADED（architecture.md 6.3 第 4 条、coding-standards 4.2）。
 */
public class OutboxHealthIndicator implements HealthIndicator {

    private static final Logger log = LoggerFactory.getLogger(OutboxHealthIndicator.class);
    private static final DateTimeFormatter OFFSET_SECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private final OutboxEventStore store;

    public OutboxHealthIndicator(OutboxEventStore store) {
        this.store = store;
    }

    @Override
    public Health health() {
        OutboxEventStore.Backlog backlog;
        try {
            backlog = store.backlog();
        } catch (RuntimeException e) {
            log.debug("outbox backlog query failed: {}", e.toString());
            return Health.down().withDetail("error", e.toString()).build();
        }
        Health.Builder builder = Health.up().withDetail("pending_count", backlog.pendingCount());
        if (backlog.oldestOccurredAt() != null) {
            builder.withDetail(
                    "oldest_pending_at",
                    backlog.oldestOccurredAt()
                            .atZone(BeijingTime.ZONE)
                            .toOffsetDateTime()
                            .format(OFFSET_SECONDS));
        }
        return builder.build();
    }
}
