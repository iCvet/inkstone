package com.inkstone.cs.domain;

import com.inkstone.common.dict.DictEnum;

/** 客服消息发送方（database.md 5.7 `cs_message.sender_type`）。 */
public enum CsSenderType implements DictEnum {
    BUYER("买家"),
    MERCHANT("商家"),
    SYSTEM("系统");

    private final String label;

    CsSenderType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
