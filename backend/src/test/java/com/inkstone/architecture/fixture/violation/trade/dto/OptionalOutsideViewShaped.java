package com.inkstone.architecture.fixture.violation.trade.dto;

import java.util.Optional;

/** 违规（6-13 规则 3）：Optional 字段出现在未标注 @ViewShaped 的类中，且未带 NON_NULL。 */
public record OptionalOutsideViewShaped(String orderNo, Optional<String> note) {}
