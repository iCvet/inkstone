package com.inkstone.cs.domain;

import com.inkstone.common.dict.DictEnum;

/** 客服消息类型（database.md 5.7 `cs_message.msg_type`）。 */
public enum CsMessageType implements DictEnum {
    TEXT("文字"),
    IMAGE("图片"),
    PRODUCT_CARD("商品卡片"),
    ORDER_CARD("订单卡片"),
    AI_TRANSCRIPT("AI 对话记录"),
    TIP("系统提示");

    private final String label;

    CsMessageType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
