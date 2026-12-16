package com.inkstone.system.domain;

import com.inkstone.common.dict.DictEnum;

/** API-394 {@code variant}：取原图或缩略图。 */
public enum FileVariant implements DictEnum {
    ORIGINAL("原图"),
    THUMB_800("800px 宽缩略图"),
    THUMB_400("400px 宽缩略图");

    private final String label;

    FileVariant(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
