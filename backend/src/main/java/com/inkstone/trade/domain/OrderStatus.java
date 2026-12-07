package com.inkstone.trade.domain;

import com.inkstone.common.dict.DictEnum;

/** 订单状态（database.md 5.9 `trd_order.status`）。 */
public enum OrderStatus implements DictEnum {
    PENDING_PAYMENT("待支付"),
    PENDING_SHIPMENT("待发货"),
    SHIPPED("已发货"),
    COMPLETED("已完成"),
    CANCELLED("已取消"),
    CLOSED("已关闭");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
