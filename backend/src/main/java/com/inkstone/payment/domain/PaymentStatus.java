package com.inkstone.payment.domain;

import com.inkstone.common.dict.DictEnum;

/** 支付单状态（database.md 5.10 `pay_payment.status`；PENDING 即有效支付单）。 */
public enum PaymentStatus implements DictEnum {
    PENDING("待支付"),
    PAID("已支付"),
    FAILED("支付失败"),
    INVALID("已失效");

    private final String label;

    PaymentStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
