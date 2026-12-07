package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 回答反馈评价（database.md 5.6 `gd_feedback.rating`）。 */
public enum FeedbackRating implements DictEnum {
    USEFUL("有用"),
    USELESS("没用");

    private final String label;

    FeedbackRating(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
