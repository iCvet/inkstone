package com.inkstone.fulfillment.domain;

import com.inkstone.common.dict.DictEnum;

/** 发货不可用原因（api/fulfillment.md 4.3 {@code ship_disabled_reason}）。 */
public enum ShipDisabledReason implements DictEnum {
    HAS_PENDING_REFUND("该订单有待处理的退款申请，请先处理售后");

    private final String label;

    ShipDisabledReason(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
