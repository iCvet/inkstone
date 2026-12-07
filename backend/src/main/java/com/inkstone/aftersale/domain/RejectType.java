package com.inkstone.aftersale.domain;

import com.inkstone.common.dict.DictEnum;

/** 售后拒绝类型（database.md 5.12 `as_aftersale.reject_type`）。 */
public enum RejectType implements DictEnum {
    MERCHANT_REJECT("拒绝申请"),
    INSPECTION_FAILED("验货不通过");

    private final String label;

    RejectType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
