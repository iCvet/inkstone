package com.inkstone.shop.domain;

import com.inkstone.common.dict.DictEnum;

/** 入驻申请状态（database.md 5.2 `shop_application.status`）。 */
public enum ApplicationStatus implements DictEnum {
    DRAFT("草稿"),
    PENDING_REVIEW("待审核"),
    APPROVED("已通过"),
    REJECTED("已驳回");

    private final String label;

    ApplicationStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
