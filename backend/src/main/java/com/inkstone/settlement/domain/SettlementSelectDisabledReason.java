package com.inkstone.settlement.domain;

import com.inkstone.common.dict.DictEnum;

/** 结算记录不可勾选原因（api/settlement.md 4.2 `select_disabled_reason`）。 */
public enum SettlementSelectDisabledReason implements DictEnum {
    NOT_SETTLEABLE("仅「可结算」的记录可以结算"),
    SHOP_FROZEN("店铺已冻结，暂停结算");

    private final String label;

    SettlementSelectDisabledReason(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
