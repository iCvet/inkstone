package com.inkstone.architecture.fixture.compliant.trade.dto;

import com.inkstone.common.money.MoneyInput;
import java.math.BigDecimal;

/** 合规：请求金额标注 @MoneyInput；响应 DTO 的金额不要求。 */
public record RefundRequest(@MoneyInput BigDecimal refundAmount) {}
