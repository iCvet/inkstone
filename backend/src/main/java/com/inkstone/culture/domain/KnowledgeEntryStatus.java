package com.inkstone.culture.domain;

import com.inkstone.common.dict.DictEnum;

/** 知识条目状态（database.md 5.5 `cul_knowledge_entry.status`）。 */
public enum KnowledgeEntryStatus implements DictEnum {
    DRAFT("草稿"),
    PUBLISHED("已发布"),
    OFFLINE("已下线");

    private final String label;

    KnowledgeEntryStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
