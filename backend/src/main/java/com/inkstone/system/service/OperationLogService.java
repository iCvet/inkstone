package com.inkstone.system.service;

import com.inkstone.common.audit.OperationLogEntry;
import com.inkstone.common.audit.OperationLogWriter;
import com.inkstone.system.domain.OperationLog;
import com.inkstone.system.mapper.OperationLogMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 操作日志写入（NFR-014，database.md 4.48）：{@link Propagation#MANDATORY} 保证与调用方的业务操作同一事务——业务回滚则日志不留，调用方
 * 不在事务中直接报错，不会出现「业务成功、日志另行提交」或相反的情况。
 */
@Service
public class OperationLogService implements OperationLogWriter {

    private final OperationLogMapper mapper;
    private final Clock clock;

    public OperationLogService(OperationLogMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void write(OperationLogEntry entry) {
        OperationLog log = new OperationLog();
        log.setOperatorType(entry.operator().type().name());
        log.setOperatorId(entry.operator().id());
        log.setOperatorName(entry.operator().displayName());
        log.setAction(entry.action().name());
        log.setTargetType(entry.targetType().name());
        log.setTargetId(entry.targetId());
        log.setReason(entry.reason());
        log.setBeforeValue(entry.beforeValue());
        log.setAfterValue(entry.afterValue());
        log.setCreatedAt(LocalDateTime.now(clock));
        mapper.insert(log);
    }
}
