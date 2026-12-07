package com.inkstone.cart.domain;

import com.inkstone.common.dict.DictEnum;

/** 购物车项状态（api/trade.md 4.6；17004 data.state）。 */
public enum CartItemState implements DictEnum {
    AVAILABLE("可勾选结算"),
    LOCKED("已被拍下"),
    INVALID("已失效");

    private final String label;

    CartItemState(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
