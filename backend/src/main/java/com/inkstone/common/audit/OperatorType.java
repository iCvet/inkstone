package com.inkstone.common.audit;

import com.inkstone.common.dict.DictEnum;

/** 操作人 / 账号类型（database.md 5.1：`acc_session.account_type`、`sys_operation_log.operator_type`）。 */
public enum OperatorType implements DictEnum {
    BUYER("买家"),
    MERCHANT("商家"),
    OPS("运营"),
    SYSTEM("系统");

    private final String label;

    OperatorType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
