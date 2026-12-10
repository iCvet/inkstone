package com.inkstone.common.audit;

/**
 * 操作日志写入接口（NFR-014，database.md 4.48；实现在 system）：关键操作在<b>业务事务内</b>调用，与业务变更同一事务提交或回滚，不在事务外
 * 补写。日志只追加，不提供修改与删除。
 */
public interface OperationLogWriter {

    /**
     * 写入一条操作日志，操作时刻取注入的 {@code Clock}。
     *
     * @throws org.springframework.transaction.IllegalTransactionStateException 调用方不在事务中
     */
    void write(OperationLogEntry entry);
}
