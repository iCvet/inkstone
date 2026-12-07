package com.inkstone.payment.domain;

import com.inkstone.common.dict.DictEnum;

/** 支付通知处理结果（database.md 5.10 `pay_notify.handle_result`；重复通知不落库）。 */
public enum NotifyHandleResult implements DictEnum {
    APPLIED("已入账"),
    RETURN_BACK("转异常款项退回");

    private final String label;

    NotifyHandleResult(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
