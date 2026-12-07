package com.inkstone.knowledge.domain;

import com.inkstone.common.dict.DictEnum;

/** 片段向量状态（database.md 5.6 `kb_chunk.embedding_status`；失败时只参与关键词检索）。 */
public enum EmbeddingStatus implements DictEnum {
    PENDING("待生成"),
    READY("已生成"),
    FAILED("生成失败");

    private final String label;

    EmbeddingStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
