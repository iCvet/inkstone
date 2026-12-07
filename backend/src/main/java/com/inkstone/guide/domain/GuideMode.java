package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 导购会话模式（database.md 5.6 `gd_session.mode`）。 */
public enum GuideMode implements DictEnum {
    AI("AI 导购中"),
    HUMAN("已转人工");

    private final String label;

    GuideMode(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
