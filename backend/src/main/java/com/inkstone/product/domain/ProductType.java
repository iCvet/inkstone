package com.inkstone.product.domain;

import com.inkstone.common.dict.DictEnum;

/** 商品类型（database.md 5.3 `prd_product.product_type`）。 */
public enum ProductType implements DictEnum {
    UNIQUE("孤品"),
    STANDARD("标准品");

    private final String label;

    ProductType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
