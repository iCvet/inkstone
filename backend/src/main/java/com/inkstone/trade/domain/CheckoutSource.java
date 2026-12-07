package com.inkstone.trade.domain;

import com.inkstone.common.dict.DictEnum;

/** 确认订单来源（database.md 5.8 `trd_checkout.source`）。 */
public enum CheckoutSource implements DictEnum {
    BUY_NOW("立即购买"),
    CART("购物车结算");

    private final String label;

    CheckoutSource(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
