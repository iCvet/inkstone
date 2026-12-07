package com.inkstone.guide.domain;

import com.inkstone.common.dict.DictEnum;

/** 导购回答状态（database.md 5.6 `gd_message.status`，只用于回答）。 */
public enum GuideMessageStatus implements DictEnum {
    STREAMING("生成中"),
    COMPLETED("已完成"),
    STOPPED("已停止"),
    FAILED("失败");

    private final String label;

    GuideMessageStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
