package com.inkstone.common.event;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 事务外发表的读写（database.md 4.51、coding-standards 5-15）：插入、租约取批、条件更新为已投递、失败退避、积压统计。时刻取注入的
 * {@link Clock}（整秒），不在 SQL 中用 {@code NOW()}。
 */
@Component
public class OutboxEventStore {

    /** 每批最多取的事件数。 */
    static final int BATCH_SIZE = 100;

    /** 租约：取批后把 {@code next_attempt_at} 推后 30 秒，期间其他实例不会再取到这些事件（TL-A06）。 */
    static final Duration LEASE = Duration.ofSeconds(30);

    /** 失败重试间隔上限（database.md 4.51：1 秒起指数退避，上限 5 分钟）。 */
    static final Duration MAX_RETRY_DELAY = Duration.ofMinutes(5);

    /** {@code last_error} 列长度（VARCHAR(500)，按字符计）。 */
    static final int LAST_ERROR_MAX_LENGTH = 500;

    private final OutboxEventMapper mapper;
    private final TransactionTemplate leaseTransaction;
    private final Clock clock;

    public OutboxEventStore(OutboxEventMapper mapper, TransactionTemplate transactionTemplate, Clock clock) {
        this.mapper = mapper;
        this.leaseTransaction = new TransactionTemplate(transactionTemplate.getTransactionManager());
        this.leaseTransaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        this.clock = clock;
    }

    LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    /** 插入待投递事件；由业务事务内的 {@link OutboxEventPublisher} 调用。 */
    void insert(OutboxEvent event) {
        mapper.insert(event);
    }

    /**
     * 租约取批：短事务内 {@code FOR UPDATE SKIP LOCKED} 取到期的待投递事件，把它们的 {@code next_attempt_at} 设为 now + 30 秒后提交。
     * 多实例并发取批时各自取到不相交的事件。
     *
     * <p>取批事务用 READ COMMITTED：默认的 REPEATABLE READ 下，{@code FOR UPDATE} 扫描索引 {@code (status, next_attempt_at)} 会加
     * 间隙锁，而推后租约要在该索引的新位置插入条目（插入意向锁），多个实例并发取批时互相等待对方的间隙锁而死锁。READ COMMITTED 不加间隙锁，
     * 每个实例只锁住自己跳过锁定取到的行。
     */
    List<OutboxEvent> lease() {
        return leaseTransaction.execute(status -> {
            LocalDateTime now = now();
            List<OutboxEvent> batch = mapper.selectList(new LambdaQueryWrapper<OutboxEvent>()
                    .eq(OutboxEvent::getStatus, OutboxEvent.PENDING)
                    .le(OutboxEvent::getNextAttemptAt, now)
                    .orderByAsc(OutboxEvent::getNextAttemptAt)
                    .last("LIMIT " + BATCH_SIZE + " FOR UPDATE SKIP LOCKED"));
            if (!batch.isEmpty()) {
                mapper.update(new LambdaUpdateWrapper<OutboxEvent>()
                        .set(OutboxEvent::getNextAttemptAt, now.plus(LEASE))
                        .set(OutboxEvent::getUpdatedAt, now)
                        .in(
                                OutboxEvent::getId,
                                batch.stream().map(OutboxEvent::getId).toList()));
            }
            return batch;
        });
    }

    /** 收到发布确认：条件更新为已投递（只有仍为待投递的行会被更新，重复确认不会重复标记）。返回是否由本次更新。 */
    boolean markSent(OutboxEvent event) {
        LocalDateTime now = now();
        return mapper.update(new LambdaUpdateWrapper<OutboxEvent>()
                        .set(OutboxEvent::getStatus, OutboxEvent.SENT)
                        .set(OutboxEvent::getSentAt, now)
                        .set(OutboxEvent::getAttemptCount, event.getAttemptCount() + 1)
                        .set(OutboxEvent::getUpdatedAt, now)
                        .eq(OutboxEvent::getId, event.getId())
                        .eq(OutboxEvent::getStatus, OutboxEvent.PENDING))
                == 1;
    }

    /** 投递失败：尝试次数 + 1，按指数退避推迟下次尝试并记录错误；仍为待投递。 */
    void markFailed(OutboxEvent event, String error) {
        LocalDateTime now = now();
        int attempts = event.getAttemptCount() + 1;
        mapper.update(new LambdaUpdateWrapper<OutboxEvent>()
                .set(OutboxEvent::getAttemptCount, attempts)
                .set(OutboxEvent::getNextAttemptAt, now.plus(retryDelay(attempts)))
                .set(OutboxEvent::getLastError, truncate(error))
                .set(OutboxEvent::getUpdatedAt, now)
                .eq(OutboxEvent::getId, event.getId())
                .eq(OutboxEvent::getStatus, OutboxEvent.PENDING));
    }

    /** 第 {@code attempts} 次失败后的重试间隔：1、2、4、8… 秒，上限 5 分钟，无次数上限。 */
    static Duration retryDelay(int attempts) {
        int exponent = Math.min(attempts - 1, 20);
        Duration delay = Duration.ofSeconds(1L << exponent);
        return delay.compareTo(MAX_RETRY_DELAY) > 0 ? MAX_RETRY_DELAY : delay;
    }

    /** 待投递积压：数量与最早事件的发生时刻（健康详情，architecture.md 6.3）。 */
    Backlog backlog() {
        Map<String, Object> row = mapper.selectBacklog();
        Number pending = row == null ? null : (Number) row.get("pending_count");
        LocalDateTime oldest = row == null ? null : (LocalDateTime) row.get("oldest_occurred_at");
        return new Backlog(pending == null ? 0 : pending.longValue(), oldest);
    }

    private static String truncate(String error) {
        if (error == null || error.length() <= LAST_ERROR_MAX_LENGTH) {
            return error;
        }
        int end = LAST_ERROR_MAX_LENGTH;
        if (Character.isHighSurrogate(error.charAt(end - 1))) {
            end--;
        }
        return error.substring(0, end);
    }

    /**
     * 待投递积压。
     *
     * @param pendingCount 待投递数量
     * @param oldestOccurredAt 最早待投递事件的发生时刻；没有积压时为 {@code null}
     */
    record Backlog(long pendingCount, LocalDateTime oldestOccurredAt) {}
}
