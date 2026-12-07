package com.inkstone.settlement.domain;

import com.inkstone.common.dict.DictEnum;

/** 结算记录状态（database.md 5.13 `stl_record.status`）。 */
public enum SettlementStatus implements DictEnum {
    PENDING("待结算"),
    SETTLEABLE("可结算"),
    SETTLED("已结算"),
    CANCELLED("已取消");

    private final String label;

    SettlementStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
