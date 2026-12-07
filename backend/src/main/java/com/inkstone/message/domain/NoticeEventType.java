package com.inkstone.message.domain;

import com.inkstone.common.dict.DictEnum;

/** 站内消息事件编码（database.md 5.14 `msg_notice.event_type`）。 */
public enum NoticeEventType implements DictEnum {
    ORDER_PAID("支付成功"),
    ORDER_TIMEOUT_CANCELLED("订单超时取消"),
    ORDER_SHIPPED("商家已发货"),
    ORDER_AUTO_CONFIRMED("系统自动确认收货"),
    AFTERSALE_AGREED("售后已同意"),
    AFTERSALE_REJECTED("售后被拒绝"),
    AFTERSALE_REFUNDED("退款成功"),
    AFTERSALE_REFUND_FAILED("退款异常"),
    AFTERSALE_CLOSED("售后已关闭"),
    RETURN_BACK_DONE("异常支付已原路退回"),
    CS_REPLIED("商家回复了客服消息或留言"),
    NEW_PAID_ORDER("新的已支付订单"),
    ORDER_CONFIRMED("买家确认收货"),
    NEW_AFTERSALE("新的售后申请"),
    AFTERSALE_DEADLINE_REMIND("售后处理截止前 12 小时提醒"),
    RETURN_SHIPPED("买家已寄回退货"),
    NEW_LEAVE_MESSAGE("新留言"),
    ARCHIVE_REVIEWED("文化档案审核结果"),
    APPLICATION_REVIEWED("入驻审核结果"),
    PRODUCT_VIOLATION("商品被违规下架"),
    SHOP_FROZEN("店铺已被冻结"),
    PRODUCT_VIOLATION_LIFTED("商品已解除违规"),
    SHOP_UNFROZEN("店铺已解除冻结"),
    SETTLEMENT_SETTLED("结算记录已结算");

    private final String label;

    NoticeEventType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
