package com.inkstone.payment.domain;

import com.inkstone.common.dict.DictEnum;

/** 退款发起方（database.md 5.10 `pay_refund.initiator_type`）。 */
public enum RefundInitiatorType implements DictEnum {
    SYSTEM("系统"),
    OPS("运营");

    private final String label;

    RefundInitiatorType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
