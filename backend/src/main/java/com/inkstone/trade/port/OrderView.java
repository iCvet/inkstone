package com.inkstone.trade.port;

/**
 * 订单类共享结构的视图（api/trade.md 1.2.2）：决定字段取舍与脱敏，脱敏一律在服务端完成。商家视图由服务端按读取时的订单状态选择
 * {@link #MERCHANT_FULL} 或 {@link #MERCHANT_MASKED}。
 */
public enum OrderView {
    /** 买家本人：不返回支付单号、渠道交易号、退回单号、失败原因。 */
    BUYER,
    /** 商家：待发货 / 已发货的订单详情、发货弹层，收货信息完整。 */
    MERCHANT_FULL,
    /** 商家：列表、其他状态的订单详情、售后、客服订单卡片，收货信息脱敏。 */
    MERCHANT_MASKED,
    /** 运营：监管、退款异常、结算。 */
    OPS,
    /** 导购订单查询（service 层）：同买家，但收货信息脱敏。 */
    GUIDE;

    /** 商家视图（完整或脱敏）。 */
    public boolean isMerchant() {
        return this == MERCHANT_FULL || this == MERCHANT_MASKED;
    }

    /** 收货信息是否脱敏（不返回完整手机号与详细地址）：商家脱敏、运营、导购（trade.md 1.2.2）。 */
    public boolean isReceiverMasked() {
        return this == MERCHANT_MASKED || this == OPS || this == GUIDE;
    }

    /** 商家或运营视图（返回操作记录、支付单号、买家脱敏信息等后台字段）。 */
    public boolean isBackOffice() {
        return isMerchant() || this == OPS;
    }
}
