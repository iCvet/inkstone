package com.inkstone.aftersale.domain;

import com.inkstone.common.dict.DictEnum;

/** 售后原因（database.md 5.12 `as_aftersale.reason`；可选范围见售后原因矩阵）。 */
public enum AftersaleReason implements DictEnum {
    SEVEN_DAYS("七天无理由"),
    NOT_AS_DESCRIBED("商品与描述不符"),
    DAMAGED("商品破损或瑕疵"),
    MISSING_OR_WRONG("少件或错发"),
    NOT_RECEIVED("未收到货"),
    OTHER("其他");

    private final String label;

    AftersaleReason(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
