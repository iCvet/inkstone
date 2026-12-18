package com.inkstone.architecture.fixture.violation.product.dto;

import java.math.BigDecimal;

/** 违规（请求金额 b）：两层嵌套的子结构漏标。 */
public record TwoLevelNestedWithoutMoneyInputRequest(Shipment shipment) {

    public record Shipment(String note, Fee fee) {}

    public record Fee(BigDecimal amount) {}
}
