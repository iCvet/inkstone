package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 抽检处理结果（database.md 5.6 `gd_feedback.audit_result`）。 */
public enum FeedbackAuditResult implements DictEnum {
    VERIFIED("核实无误"),
    KB_FIXED("已修正知识库"),
    OTHER("其他");

    private final String label;

    FeedbackAuditResult(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
