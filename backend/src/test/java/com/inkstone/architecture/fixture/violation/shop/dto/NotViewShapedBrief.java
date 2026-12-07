package com.inkstone.architecture.fixture.violation.shop.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/** 违规（6-13 规则 1）：带 NON_NULL 组件的响应结构未标注 @ViewShaped。 */
public record NotViewShapedBrief(
        Long shopId,
        @JsonInclude(JsonInclude.Include.NON_NULL) String logoUrl) {}
