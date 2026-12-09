package com.inkstone.common.time;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 截止时刻判定（NFR-018，coding-standards 6-9）：截止时刻之前的操作有效，截止时刻当刻起（含）按已到期处理。
 *
 * <p>{@code now} 必须取自注入的、截断到秒的 {@link java.time.Clock}，与库中 {@code DATETIME(0)} 的截止时刻同为整秒，边界才稳定（TL-A05）。
 * 扫描任务的 SQL 条件 {@code xxx_deadline <= ?} 与本方法口径相同。
 */
public final class Deadlines {

    private Deadlines() {}

    /** {@code now >= deadline} 即已到期。 */
    public static boolean isExpired(LocalDateTime deadline, LocalDateTime now) {
        Objects.requireNonNull(deadline, "deadline");
        Objects.requireNonNull(now, "now");
        return !now.isBefore(deadline);
    }
}
