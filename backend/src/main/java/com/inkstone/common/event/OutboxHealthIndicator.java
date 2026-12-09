package com.inkstone.common.event;

import com.inkstone.common.time.BeijingTime;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

/** 健康详情中的事务外发表积压（architecture.md 6.3）：待投递数量 {@code pending_count} 与最早事件时刻 {@code oldest_pending_at}。 */
public class OutboxHealthIndicator implements HealthIndicator {

    private final OutboxEventStore store;

    public OutboxHealthIndicator(OutboxEventStore store) {
        this.store = store;
    }

    @Override
    public Health health() {
        OutboxEventStore.Backlog backlog = store.backlog();
        Health.Builder builder = Health.up().withDetail("pending_count", backlog.pendingCount());
        if (backlog.oldestOccurredAt() != null) {
            builder.withDetail(
                    "oldest_pending_at",
                    backlog.oldestOccurredAt()
                            .atZone(BeijingTime.ZONE)
                            .toOffsetDateTime()
                            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        }
        return builder.build();
    }
}
