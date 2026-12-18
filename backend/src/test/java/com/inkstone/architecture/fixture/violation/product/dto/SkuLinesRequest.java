package com.inkstone.architecture.fixture.violation.product.dto;

import java.util.List;

/** 违规（请求金额 b）：{@code List<顶层子结构>} 中漏标（{@code SkuLinesRequest.lines[] → SkuLine.price}），证明按字段可达而非按类名。 */
public record SkuLinesRequest(List<SkuLine> lines) {}
