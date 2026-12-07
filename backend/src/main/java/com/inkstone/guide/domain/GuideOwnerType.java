package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 导购会话归属（database.md 5.6 `gd_session.owner_type`）。 */
public enum GuideOwnerType implements DictEnum {
    BUYER("买家"),
    GUEST("游客");

    private final String label;

    GuideOwnerType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
