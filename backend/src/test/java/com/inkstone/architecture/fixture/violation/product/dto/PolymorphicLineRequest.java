package com.inkstone.architecture.fixture.violation.product.dto;

/** 违规（请求金额 b）：子结构声明为接口，其实现类中的金额无法检查。 */
public record PolymorphicLineRequest(PriceLine line) {}
