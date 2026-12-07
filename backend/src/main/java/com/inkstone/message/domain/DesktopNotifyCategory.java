package com.inkstone.message.domain;

import com.inkstone.common.dict.DictEnum;

/** 桌面通知类别（database.md 5.14，只在客户端本地设置，不落库）。 */
public enum DesktopNotifyCategory implements DictEnum {
    CS_REPLY("客服回复"),
    ORDER_SHIPPED("订单已发货"),
    AFTERSALE_CHANGED("售后状态变化"),
    PAY_REMINDER("待支付剩余 5 分钟");

    private final String label;

    DesktopNotifyCategory(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
