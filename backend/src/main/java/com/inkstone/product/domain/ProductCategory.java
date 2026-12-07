package com.inkstone.product.domain;

import com.inkstone.common.dict.DictEnum;

/** 商品类目（database.md 5.3 `prd_product.category`，固定三类）。 */
public enum ProductCategory implements DictEnum {
    INKSTONE("砚台"),
    TEA_TRAY("石茶盘（茶海）"),
    ORNAMENT("案头摆件");

    private final String label;

    ProductCategory(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
