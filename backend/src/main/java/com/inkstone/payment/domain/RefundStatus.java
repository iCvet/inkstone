package com.inkstone.payment.domain;

import com.inkstone.common.dict.DictEnum;

/** 退款请求状态（database.md 5.10 `pay_refund.status`）。 */
public enum RefundStatus implements DictEnum {
    PROCESSING("处理中"),
    SUCCEEDED("成功"),
    FAILED("失败");

    private final String label;

    RefundStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
