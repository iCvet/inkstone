package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 导购意图（database.md 5.6 `gd_message.intent`）。 */
public enum GuideIntent implements DictEnum {
    PRODUCT_INQUIRY("商品咨询"),
    CULTURE("文化讲解"),
    RECOMMEND("推荐与送礼"),
    ORDER_QUERY("订单与售后查询"),
    TRANSFER("转人工"),
    BOUNDARY("边界类"),
    OUT_OF_SCOPE("无关问题");

    private final String label;

    GuideIntent(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
