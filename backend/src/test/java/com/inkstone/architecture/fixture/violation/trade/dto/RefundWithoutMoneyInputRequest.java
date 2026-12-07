package com.inkstone.architecture.fixture.violation.trade.dto;

import java.math.BigDecimal;

/** 违规（请求金额）：请求 DTO 的 BigDecimal 金额未标注 @MoneyInput。 */
public record RefundWithoutMoneyInputRequest(BigDecimal refundAmount) {}
