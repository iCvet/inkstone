package com.inkstone.architecture.fixture.violation.system.domain;

/** 被写入的目标实体，本身合规。 */
public class OperationLog {

    private String operatorName;

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }
}
