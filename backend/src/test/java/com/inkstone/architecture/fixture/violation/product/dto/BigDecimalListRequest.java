package com.inkstone.architecture.fixture.violation.product.dto;

import java.math.BigDecimal;
import java.util.List;

/** 违规（请求金额 b）：金额作容器元素，@MoneyInput 不作用于元素。 */
public record BigDecimalListRequest(List<BigDecimal> prices) {}
