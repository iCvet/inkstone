package com.inkstone.trade.domain;

import com.inkstone.common.dict.DictEnum;

/** 确认收货不可用原因（api/trade.md 4.5 {@code confirm_receipt_disabled_reason}）。 */
public enum ConfirmReceiptDisabledReason implements DictEnum {
    HAS_ACTIVE_AFTERSALE("订单有进行中的售后，暂不能确认收货");

    private final String label;

    ConfirmReceiptDisabledReason(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
