package com.inkstone.architecture.fixture.compliant.trade.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkstone.common.web.ViewShaped;
import java.util.Optional;

/** 合规（6-13）：视图外字段 NON_NULL、视图内可空字段 Optional + NON_NULL，标注 @ViewShaped，只经工厂构造。 */
@ViewShaped
public record PaymentView(
        String channel,
        @JsonInclude(JsonInclude.Include.NON_NULL) String payNo,
        @JsonInclude(JsonInclude.Include.NON_NULL) Optional<String> failureReason) {

    public static PaymentView of(boolean backOffice, String channel, String payNo, String failureReason) {
        return new PaymentView(
                channel, backOffice ? payNo : null, backOffice ? Optional.ofNullable(failureReason) : null);
    }
}
