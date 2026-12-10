package com.inkstone.architecture.fixture.compliant.system.service;

import com.inkstone.architecture.fixture.compliant.system.domain.OperationLog;

/** 合规：只有 OperationLogService 写操作人展示名。 */
public class OperationLogService {

    public OperationLog write(String displayName) {
        OperationLog log = new OperationLog();
        log.setOperatorName(displayName);
        return log;
    }
}
