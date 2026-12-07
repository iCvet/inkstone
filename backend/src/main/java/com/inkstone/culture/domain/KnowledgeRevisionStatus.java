package com.inkstone.culture.domain;

import com.inkstone.common.dict.DictEnum;

/** 知识条目修订状态（database.md 5.5 `cul_knowledge_revision.status`；DRAFT 即草稿 / 修订稿）。 */
public enum KnowledgeRevisionStatus implements DictEnum {
    DRAFT("草稿 / 修订稿"),
    PUBLISHED("当前发布"),
    SUPERSEDED("已被替换");

    private final String label;

    KnowledgeRevisionStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
