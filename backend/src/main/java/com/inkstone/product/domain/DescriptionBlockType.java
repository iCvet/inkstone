package com.inkstone.product.domain;

import com.inkstone.common.dict.DictEnum;

/** 商品描述块类型（api/product.md 4.1 {@code description[].type}，Q-09：只有文字块与图片块，不收 HTML）。 */
public enum DescriptionBlockType implements DictEnum {
    TEXT("文字"),
    IMAGE("图片");

    private final String label;

    DescriptionBlockType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
