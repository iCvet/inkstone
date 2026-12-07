package com.inkstone.trade.domain;

import com.inkstone.common.dict.DictEnum;

/**
 * 七天无理由属性（api/trade.md 4.1 {@code seven_day_return}；库中为 {@code trd_order_item.is_seven_day_return}，孤品 0、标准品 1）。
 */
public enum SevenDayReturn implements DictEnum {
    SUPPORTED("支持"),
    NOT_SUPPORTED("不支持");

    private final String label;

    SevenDayReturn(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }

    /** 由快照列 {@code is_seven_day_return} 转换。 */
    public static SevenDayReturn of(boolean isSevenDayReturn) {
        return isSevenDayReturn ? SUPPORTED : NOT_SUPPORTED;
    }
}
