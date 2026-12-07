package com.inkstone.trade.domain;

import com.inkstone.common.dict.DictEnum;

/** 订单完成方式（database.md 5.9 `trd_order.complete_method`，REQ-033）。 */
public enum CompleteMethod implements DictEnum {
    BUYER_CONFIRMED("买家确认"),
    AUTO_CONFIRMED("系统自动确认");

    private final String label;

    CompleteMethod(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
