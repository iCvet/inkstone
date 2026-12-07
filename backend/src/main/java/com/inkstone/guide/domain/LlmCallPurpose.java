package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 大模型调用用途（database.md 5.6 `gd_llm_call.purpose`，全部计入当月费用 P-18）。 */
public enum LlmCallPurpose implements DictEnum {
    INTENT("意图识别"),
    ANSWER("回答生成"),
    EMBEDDING("向量生成");

    private final String label;

    LlmCallPurpose(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
