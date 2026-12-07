package com.inkstone.payment.domain;

import com.inkstone.common.dict.DictEnum;

/** 支付渠道（database.md 5.10 `pay_payment.channel`、`pay_refund.channel`）。 */
public enum PayChannel implements DictEnum {
    MOCK("模拟支付"),
    ALIPAY_SANDBOX("支付宝（沙箱）");

    private final String label;

    PayChannel(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
