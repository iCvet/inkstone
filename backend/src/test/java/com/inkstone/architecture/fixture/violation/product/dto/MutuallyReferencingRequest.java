package com.inkstone.architecture.fixture.violation.product.dto;

import java.math.BigDecimal;
import java.util.List;

/** 违规（请求金额 b）：子结构互相引用（展开须去重、不死循环），其中一个漏标。 */
public record MutuallyReferencingRequest(Node node) {

    public record Node(String label, List<Link> links) {}

    public record Link(Node back, BigDecimal amount) {}
}
