package com.inkstone.cart.domain;

import com.inkstone.common.dict.DictEnum;

/** 购物车项失效原因（api/trade.md 4.6；17004 data.invalid_reason）。 */
public enum CartInvalidReason implements DictEnum {
    SOLD("商品已售出"),
    OFF_SHELF("商品已下架"),
    SOLD_OUT("已售罄");

    private final String label;

    CartInvalidReason(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
