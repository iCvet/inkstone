package com.inkstone.common.id;

/** 业务编号类型与前缀（database.md 第 6 节）。 */
public enum BizNoType {
    /** 订单号，无前缀。 */
    ORDER(""),
    /** 支付单号。 */
    PAYMENT("ZF"),
    /** 售后单号。 */
    AFTERSALE("SH"),
    /** 结算记录号。 */
    SETTLEMENT_RECORD("JS"),
    /** 结算批次号。 */
    SETTLEMENT_BATCH("PC"),
    /** 异常款项退回单号。 */
    RETURN_BACK("TH"),
    /** 渠道退款单号（重试沿用首次的号，唯一性由发号器保证）。 */
    REFUND("TK");

    private final String prefix;

    BizNoType(String prefix) {
        this.prefix = prefix;
    }

    public String prefix() {
        return prefix;
    }

    /** 发号计数键中的类型段（订单号无前缀，用 {@code ORDER}）：{@code ink:{env}:bizno:SH:20261125093000}。 */
    String keyToken() {
        return prefix.isEmpty() ? name() : prefix;
    }
}
