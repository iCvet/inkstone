package com.inkstone.architecture.fixture.violation.product.dto;

import java.math.BigDecimal;

/** 违规（请求金额 b）：顶层 {@code Input} 子结构的金额漏标 @MoneyInput；本身也是 (b) 的起点。 */
public record UnmarkedSkuInput(BigDecimal price, Integer stock) {}
