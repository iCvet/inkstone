package com.inkstone.aftersale.domain;

import com.inkstone.common.dict.DictEnum;

/** 售后当前阶段截止类型（api/aftersale.md 4.1 `current_deadline_type`）。 */
public enum AftersaleDeadlineType implements DictEnum {
    HANDLE("商家处理截止"),
    RETURN("寄回截止"),
    RECEIVE("商家收货截止");

    private final String label;

    AftersaleDeadlineType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
