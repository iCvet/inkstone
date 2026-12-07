package com.inkstone.shop.domain;

import com.inkstone.common.dict.DictEnum;

/** 入驻主体类型（database.md 5.2 `shop_application.entity_type`）。 */
public enum EntityType implements DictEnum {
    INDIVIDUAL("个人"),
    INDIVIDUAL_BUSINESS("个体工商户"),
    ENTERPRISE("企业");

    private final String label;

    EntityType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
