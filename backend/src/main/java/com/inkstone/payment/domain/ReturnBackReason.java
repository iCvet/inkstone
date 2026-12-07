package com.inkstone.payment.domain;

import com.inkstone.common.dict.DictEnum;

/** 异常款项退回原因（database.md 5.10 `pay_return_back.reason`）。 */
public enum ReturnBackReason implements DictEnum {
    ORDER_CANCELLED("订单已取消后到账"),
    PAYMENT_INVALID("支付单已失效后到账"),
    DUPLICATE_PAYMENT("重复付款"),
    AMOUNT_MISMATCH("金额不一致");

    private final String label;

    ReturnBackReason(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
