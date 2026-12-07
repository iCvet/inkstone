package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 边界类子编码（database.md 5.6 `gd_message.boundary_type`，只在 intent = BOUNDARY 时记录）。 */
public enum BoundaryType implements DictEnum {
    PRICE_CHANGE("改价优惠"),
    APPRAISAL("鉴定估价"),
    INVESTMENT("升值投资"),
    ANTIQUE("古砚文物"),
    PRIVACY("他人隐私"),
    IMPROPER_GIFT("不正当送礼"),
    INJECTION("提示注入"),
    ABUSE("辱骂骚扰"),
    NON_CHINESE("非中文");

    private final String label;

    BoundaryType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
