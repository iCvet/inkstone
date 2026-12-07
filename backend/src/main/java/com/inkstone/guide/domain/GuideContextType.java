package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 导购上下文类型（database.md 5.6 `gd_session.context_type`、`gd_message.context_type`；无上下文为 null）。 */
public enum GuideContextType implements DictEnum {
    PRODUCT("商品"),
    SHOP("店铺"),
    ORDER("订单"),
    KNOWLEDGE_ENTRY("知识条目");

    private final String label;

    GuideContextType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
