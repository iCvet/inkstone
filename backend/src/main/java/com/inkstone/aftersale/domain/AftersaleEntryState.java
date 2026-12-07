package com.inkstone.aftersale.domain;

import com.inkstone.common.dict.DictEnum;

/** 售后入口状态（api/aftersale.md 4.3 `aftersale_entry.state`）。 */
public enum AftersaleEntryState implements DictEnum {
    APPLY("可申请"),
    IN_PROGRESS("售后处理中"),
    EXPIRED("已超过售后期"),
    LIMIT_REACHED("次数已达上限"),
    FULLY_REFUNDED("已全部退款"),
    NONE("不显示入口");

    private final String label;

    AftersaleEntryState(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
