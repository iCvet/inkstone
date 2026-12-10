package com.inkstone.architecture.fixture.violation.system.service;

import com.inkstone.architecture.fixture.violation.system.domain.OperationLog;

/** 违规：OperationLogService 之外直接写操作人展示名（绕过 Operator 工厂）。 */
public class OperatorNameWriter {

    public void rename(OperationLog log) {
        log.setOperatorName("运营管理员（伪造）");
    }
}
