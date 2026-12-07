package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 导购消息角色（database.md 5.6 `gd_message.role`）。 */
public enum GuideMessageRole implements DictEnum {
    USER("买家提问"),
    ASSISTANT("导购回答"),
    DIVIDER("分隔提示");

    private final String label;

    GuideMessageRole(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
