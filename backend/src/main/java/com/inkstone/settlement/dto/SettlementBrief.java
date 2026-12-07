package com.inkstone.settlement.dto;

import com.inkstone.settlement.domain.SettlementStatus;
import com.inkstone.trade.port.OrderViewBlock;
import java.math.BigDecimal;

/** 结算记录摘要（api/settlement.md 4.1，订单详情 {@code settlement}，商家 / 运营视图）。 */
public record SettlementBrief(String recordNo, SettlementStatus status, BigDecimal merchantAmount)
        implements OrderViewBlock.Settlement {}
