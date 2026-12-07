package com.inkstone.product.domain;

import com.inkstone.common.dict.DictEnum;

/** 商品状态（database.md 5.3 `prd_product.status`；买家端 LOCKED 显示「已被拍下」）。 */
public enum ProductStatus implements DictEnum {
    DRAFT("草稿"),
    ON_SALE("在售"),
    LOCKED("已锁定"),
    SOLD("已售出"),
    OFF_SHELF("已下架"),
    VIOLATION_OFF("违规下架"),
    DELETED("已删除");

    private final String label;

    ProductStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
