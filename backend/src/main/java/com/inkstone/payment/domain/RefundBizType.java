package com.inkstone.payment.domain;

import com.inkstone.common.dict.DictEnum;

/** 退款业务类型（database.md 5.10 `pay_refund.biz_type`）。 */
public enum RefundBizType implements DictEnum {
    AFTERSALE("售后退款"),
    RETURN_BACK("异常款项退回");

    private final String label;

    RefundBizType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
