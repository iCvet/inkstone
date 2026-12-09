package com.inkstone.common.event;

import com.inkstone.common.error.DuplicateKeys;
import org.springframework.dao.DuplicateKeyException;

/**
 * 消费幂等工具（architecture.md 3.9.2、coding-standards 7.3-4）：至少一次投递意味着同一事件可能被消费多次，消费者以业务唯一键（含事件 ID，
 * 如 {@code msg_notice} 的「事件 ID + 接收方类型 + 接收方 ID」）插入结果，重复插入即视为已处理。不设通用消费记录表；只处理特定状态的
 * 消费者（如退款执行只处理「处理中」的请求）改用条件更新，不需要本工具。
 */
public final class ConsumerIdempotency {

    private ConsumerIdempotency() {}

    /**
     * 执行一次插入；因 {@code uniqueIndex} 冲突失败时说明该事件已处理过，返回 {@code false} 且不抛异常。撞上其他唯一约束的冲突原样抛出。
     * 冲突只回滚这一条语句，调用方所在的事务可以继续——前提是 {@code insert} 直接执行 mapper 插入，<b>不得经过 {@code @Transactional}
     * 代理</b>（异常穿过事务代理会把外层事务标记为只能回滚，提交时抛 {@code UnexpectedRollbackException}）。
     *
     * @param uniqueIndex 含事件 ID 的业务唯一索引名（schema.sql，如 {@code uk_msg_notice_event_id_receiver_type_receiver_id}）
     * @param insert 执行一条插入
     * @return 本次是否插入成功（{@code false} = 重复投递，已忽略）
     */
    public static boolean insertOnce(String uniqueIndex, Runnable insert) {
        if (uniqueIndex == null || uniqueIndex.isBlank()) {
            throw new IllegalArgumentException("uniqueIndex is required");
        }
        try {
            insert.run();
            return true;
        } catch (DuplicateKeyException e) {
            if (!DuplicateKeys.isOnIndex(e, uniqueIndex)) {
                throw e;
            }
            return false;
        }
    }
}
