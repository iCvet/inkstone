package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 分隔提示类型（database.md 5.6 `gd_message.divider_type`，只用于 role = DIVIDER）。 */
public enum DividerType implements DictEnum {
    CONTEXT_SWITCHED("已切换上下文"),
    CONTEXT_REMOVED("上下文已解除"),
    TRANSFERRED("已转接商家客服"),
    RETURNED_TO_AI("已返回 AI 导购");

    private final String label;

    DividerType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
