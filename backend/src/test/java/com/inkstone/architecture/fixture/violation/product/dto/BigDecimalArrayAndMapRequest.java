package com.inkstone.architecture.fixture.violation.product.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 违规（请求金额 b）：金额作数组元素、Map 值、多层容器的元素。 */
public record BigDecimalArrayAndMapRequest(
        BigDecimal[] refunds, Map<String, BigDecimal> fees, List<List<BigDecimal>> tiers) {}
