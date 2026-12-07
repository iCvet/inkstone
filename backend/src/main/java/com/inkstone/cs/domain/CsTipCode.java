package com.inkstone.cs.domain;

import com.inkstone.common.dict.DictEnum;

/** 客服系统提示编码（database.md 5.7 `cs_message.tip_code`；MERCHANT_BUSY 只给买家看）。 */
public enum CsTipCode implements DictEnum {
    MERCHANT_OFFLINE("商家暂不在线（留言提示）"),
    MERCHANT_BUSY("商家可能正忙");

    private final String label;

    CsTipCode(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
