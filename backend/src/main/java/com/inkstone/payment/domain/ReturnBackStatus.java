package com.inkstone.payment.domain;

import com.inkstone.common.dict.DictEnum;

/** 异常款项退回状态（database.md 5.10 `pay_return_back.status`；买家端 FAILED 仍显示「正在原路退回」）。 */
public enum ReturnBackStatus implements DictEnum {
    RETURNING("退回中"),
    RETURNED("已退回"),
    FAILED("退回失败");

    private final String label;

    ReturnBackStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
