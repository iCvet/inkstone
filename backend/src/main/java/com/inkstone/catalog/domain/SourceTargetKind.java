package com.inkstone.catalog.domain;

import com.inkstone.common.dict.DictEnum;

/** 来源跳转目标类型（api/catalog.md 3.5 {@code target.kind}）。 */
public enum SourceTargetKind implements DictEnum {
    PRODUCT_CULTURE_STORY("商品详情 · 文化故事"),
    KNOWLEDGE_ENTRY("知识条目详情");

    private final String label;

    SourceTargetKind(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
