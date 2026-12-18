package com.inkstone.architecture.fixture.violation.product.dto;

/** 违规（请求金额 b）：请求引用的顶层 {@code Input} 子结构漏标（{@code UpdateSkuWithUnmarkedInputRequest.sku → UnmarkedSkuInput.price}）。 */
public record UpdateSkuWithUnmarkedInputRequest(Long skuId, UnmarkedSkuInput sku) {}
