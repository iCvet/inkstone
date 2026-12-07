package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 回答反馈原因（database.md 5.6 `gd_feedback.reason`，只在「没用」时）。 */
public enum FeedbackReason implements DictEnum {
    INACCURATE("内容不准确"),
    NOT_ANSWERED("没有回答我的问题"),
    UNTRUSTED_SOURCE("来源不可信"),
    OTHER("其他");

    private final String label;

    FeedbackReason(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
