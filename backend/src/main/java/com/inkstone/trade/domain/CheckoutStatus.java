package com.inkstone.trade.domain;

import com.inkstone.common.dict.DictEnum;

/** 确认订单状态（database.md 5.8 `trd_checkout.status`）。 */
public enum CheckoutStatus implements DictEnum {
    OPEN("未提交"),
    SUBMITTED("已提交");

    private final String label;

    CheckoutStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
