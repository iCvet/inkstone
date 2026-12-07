package com.inkstone.settlement.domain;

import com.inkstone.common.dict.DictEnum;

/** 结算记录状态说明（api/settlement.md 4.2 `status_note`）。 */
public enum SettlementStatusNote implements DictEnum {
    FREEZING("冻结中"),
    FREEZING_WITH_AFTERSALE("冻结中 · 有进行中的售后"),
    HELD_BY_AFTERSALE("冻结期已满，有进行中的售后"),
    SETTLEABLE("冻结期已满，可执行结算"),
    SHOP_FROZEN("店铺已冻结，暂停结算"),
    SETTLED("已结算"),
    ALL_REFUNDED("订单已全部退款");

    private final String label;

    SettlementStatusNote(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
