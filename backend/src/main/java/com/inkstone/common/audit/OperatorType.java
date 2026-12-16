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

    /**
     * 是否为可登录的账号类型（{@code acc_session.account_type}、{@code acc_login_guard.account_type} 的允许集合）：{@link #SYSTEM}
     * 只用于操作日志的操作人（database.md 5.1）。
     */
    public boolean isAccountType() {
        return this != SYSTEM;
    }
}
