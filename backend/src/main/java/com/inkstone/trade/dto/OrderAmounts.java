package com.inkstone.trade.dto;

import java.math.BigDecimal;

/**
 * 订单金额（api/trade.md 4.4 {@code amounts}）。
 *
 * @param freightAmount 运费，首期固定 0
 * @param paidAmount 实付金额；未付为 null
 */
public record OrderAmounts(
        BigDecimal goodsAmount,
        BigDecimal freightAmount,
        BigDecimal payableAmount,
        BigDecimal paidAmount,
        BigDecimal refundedAmount) {}
