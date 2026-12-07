package com.inkstone.shop.domain;

import com.inkstone.common.dict.DictEnum;

/** 店铺状态（database.md 5.2 `shop.status`；买家端 FROZEN 显示「店铺暂停营业」）。 */
public enum ShopStatus implements DictEnum {
    OPEN("营业中"),
    FROZEN("已冻结");

    private final String label;

    ShopStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
