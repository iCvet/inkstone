package com.inkstone.product.domain;

import com.inkstone.common.dict.DictEnum;

/** 石茶盘排水方式（database.md 5.3 `prd_product.drainage_type`）。 */
public enum DrainageType implements DictEnum {
    STORAGE("储水式"),
    DRAIN("排水式"),
    NONE("无");

    private final String label;

    DrainageType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
