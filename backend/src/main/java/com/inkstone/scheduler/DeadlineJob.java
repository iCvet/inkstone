package com.inkstone.scheduler;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 截止时刻到期任务（architecture.md 3.5，coding-standards 5-10）：只实现「取 ID」与「单条处理」，调度、分批、逐条隔离与日志由
 * {@link DeadlineScanner} 负责。
 *
 * <p>实现类放在 {@code scheduler} 包并注册为 Bean，两个方法都委托给所属模块的 service（scheduler 不碰 mapper、不开事务、不写业务
 * 规则，coding-standards 3.1）：
 *
 * <ol>
 *   <li>{@link #findDue}：<b>无锁</b>按截止时刻索引取到期对象，按 {@code (截止列, id)} 升序、<b>键集续批</b>：
 *       <pre>{@code
 * SELECT id, xxx_deadline AS sort_at FROM t
 *  WHERE status = ? AND xxx_deadline <= #{now}
 *    AND (xxx_deadline > #{after.sortAt} OR (xxx_deadline = #{after.sortAt} AND id > #{after.id}))  -- 仅 after != null 时
 *  ORDER BY xxx_deadline, id
 *  LIMIT #{limit}
 * }</pre>
 *       续批条件写展开的 {@code OR}，不写行构造器 {@code (a, b) > (?, ?)}。没有合适时间列的任务只按 {@code id} 排序，{@code sort_at}
 *       为 {@code null}，续批条件为 {@code id > #{after.id}}。游标由扫描器传入，任务不得自行记忆。
 *   <li>{@link #process}：service 的 {@code @Transactional} 方法，每个 ID 一个<b>独立短事务</b>：按全局加锁顺序加锁，被处理对象用
 *       {@code … WHERE id = ? AND status = ? AND xxx_deadline <= ? FOR UPDATE SKIP LOCKED} 复核，取不到即已被其他实例或用户操作处理，
 *       返回 {@link Outcome#SKIPPED}；否则条件更新落库（同事务写事务外发表），返回 {@link Outcome#PROCESSED}。
 * </ol>
 *
 * <p>多实例各自运行扫描器，同一条目只会被一个实例处理（逐条 {@code SKIP LOCKED} 复核，不需要分布式锁）。需要外部调用的任务继承
 * {@link ExternalCallDeadlineJob}。
 */
public interface DeadlineJob {

    /** 任务名：日志与 MDC {@code job} 使用，全局唯一，如 {@code PAY_TIMEOUT}。 */
    String name();

    /**
     * 无锁取截止时刻 ≤ {@code now} 的对象，按 {@code (截止列, id)} 升序，从 {@code after} 之后取，至多 {@code limit} 条。
     *
     * @param now 本批的当前时刻（注入的 Clock，整秒）
     * @param after 上一批末行；第一批为 {@code null}
     * @param limit 每批上限（{@link DeadlineScanner#BATCH_SIZE}）
     */
    List<DueItem> findDue(LocalDateTime now, DueItem after, int limit);

    /**
     * 在独立短事务中处理一条：加锁复核状态与截止时刻（≤ {@code now}）后条件更新。
     *
     * @param id {@link #findDue} 取到的 ID
     * @param now 与取 ID 相同的本批时刻
     */
    Outcome process(long id, LocalDateTime now);

    /** 单条处理结果。 */
    enum Outcome {
        /** 本次落库。 */
        PROCESSED,
        /** 复核未通过（已被其他实例或用户操作处理、状态已变、截止时刻已顺延），未落库。 */
        SKIPPED
    }
}
