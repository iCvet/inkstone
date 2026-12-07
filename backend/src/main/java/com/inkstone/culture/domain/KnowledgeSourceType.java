package com.inkstone.culture.domain;

import com.inkstone.common.dict.DictEnum;

/** 知识条目出处类型（database.md 5.5 `cul_knowledge_source.source_type`）。 */
public enum KnowledgeSourceType implements DictEnum {
    BOOK("书籍"),
    PAPER("论文"),
    WEBSITE("官方或机构网站"),
    MUSEUM("博物馆资料"),
    OTHER("其他");

    private final String label;

    KnowledgeSourceType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
