package com.inkstone.scheduler;

import java.time.LocalDateTime;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 需要外部调用的到期任务模板（architecture.md 3.5、coding-standards 5-5 / 5-10 ③）：取消前向支付通道确认、退款、补查等。每条先在
 * <b>事务外</b>调用外部能力，再开<b>短事务</b>加锁复核并落库；与用户操作并发时「先完成者为准」——复核发现对象已被处理即跳过。
 *
 * <p>两步都委托给 service：{@link #callExternal} 调用不带事务的 service 方法（其内部经 integration 端口调用外部能力），
 * {@link #applyInTransaction} 调用 {@code @Transactional} 的复核落库方法（同 {@link DeadlineJob#process} 的写法）。外部调用失败时抛出异常，
 * 本条计为失败、不进入落库，下个周期重新到期再试；外部调用的「失败也可继续」口径（如取消前确认失败照常取消，5.3）由
 * {@link #callExternal} 返回相应结果表达，不抛异常。
 *
 * @param <R> 外部调用结果
 */
public abstract class ExternalCallDeadlineJob<R> implements DeadlineJob {

    /** 事务外调用外部能力；本方法执行时不得处于事务中（持锁等待外部响应会放大锁持有时间）。 */
    protected abstract R callExternal(long id, LocalDateTime now);

    /** 短事务内加锁复核并按外部调用结果落库。 */
    protected abstract Outcome applyInTransaction(long id, R externalResult, LocalDateTime now);

    @Override
    public final Outcome process(long id, LocalDateTime now) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException(
                    "deadline job " + name() + " must call external services outside of a transaction");
        }
        R externalResult = callExternal(id, now);
        return applyInTransaction(id, externalResult, now);
    }
}
