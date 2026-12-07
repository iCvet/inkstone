package com.inkstone.knowledge.domain;

import com.inkstone.common.dict.DictEnum;

/** 知识来源类型（database.md 5.6 `kb_chunk.source_type`、`gd_message_source.source_type`）。 */
public enum ChunkSourceType implements DictEnum {
    ARCHIVE("商品文化档案"),
    ENTRY("平台知识库");

    private final String label;

    ChunkSourceType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
