package com.inkstone.product.domain;

import com.inkstone.common.dict.DictEnum;

/** 商品媒体类型（database.md 5.3 `prd_media.media_type`）。 */
public enum ProductMediaType implements DictEnum {
    IMAGE("图片"),
    VIDEO("视频");

    private final String label;

    ProductMediaType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
