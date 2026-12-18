package com.inkstone.architecture.fixture.violation.product.dto;

import java.math.BigDecimal;

/** 违规（请求金额 b）的子结构：顶层类型，既不是请求类的嵌套类，也不以 Input 结尾（不是 (b) 的起点），只能沿字段到达。 */
public record SkuLine(String specName, BigDecimal price) {}
