package com.inkstone.message.domain;

import com.inkstone.common.dict.DictEnum;

/** 站内消息 / 桌面通知跳转目标类型（database.md 5.14 `msg_notice.target_type`；CASHIER 只用于桌面通知，不进 msg_notice）。 */
public enum NoticeTargetType implements DictEnum {
    ORDER("订单"),
    AFTERSALE("售后单"),
    CS_CONVERSATION("客服会话"),
    PRODUCT("商品"),
    ARCHIVE("文化档案"),
    APPLICATION("入驻申请"),
    SETTLEMENT("结算记录"),
    SHOP("店铺"),
    CASHIER("收银台");

    private final String label;

    NoticeTargetType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
