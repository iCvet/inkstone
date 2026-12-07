package com.inkstone.aftersale.domain;

import com.inkstone.common.dict.DictEnum;

/** 售后类型（database.md 5.12 `as_aftersale.aftersale_type`）。 */
public enum AftersaleType implements DictEnum {
    REFUND_ONLY("仅退款"),
    RETURN_REFUND("退货退款");

    private final String label;

    AftersaleType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
