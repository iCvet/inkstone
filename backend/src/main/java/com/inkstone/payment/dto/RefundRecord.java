package com.inkstone.payment.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkstone.common.web.ViewShaped;
import com.inkstone.payment.domain.PayChannel;
import com.inkstone.payment.domain.RefundInitiatorType;
import com.inkstone.payment.domain.RefundStatus;
import com.inkstone.trade.port.OrderView;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * 退款记录（api/payment.md 4.3，售后详情、退款异常详情）：每次发起一条，对应 {@code pay_refund} 一行。视图外的字段为 Java null，不输出。
 *
 * @param completedAt 成功 / 失败时间
 * @param channelRefundNo 渠道退款单号 {@code TK…}
 * @param initiatorType 发起方（商家、运营）
 * @param failureReason 渠道返回的失败原因（运营）；{@code Optional.empty()} 输出 null
 */
@ViewShaped
public record RefundRecord(
        BigDecimal amount,
        PayChannel channel,
        RefundStatus status,
        OffsetDateTime requestedAt,
        OffsetDateTime completedAt,
        String channelRefundNo,
        @JsonInclude(JsonInclude.Include.NON_NULL) RefundInitiatorType initiatorType,
        @JsonInclude(JsonInclude.Include.NON_NULL) Optional<String> failureReason) {

    /** 按视图取舍字段。 */
    public static RefundRecord of(
            OrderView view,
            BigDecimal amount,
            PayChannel channel,
            RefundStatus status,
            OffsetDateTime requestedAt,
            OffsetDateTime completedAt,
            String channelRefundNo,
            RefundInitiatorType initiatorType,
            String failureReason) {
        return new RefundRecord(
                amount,
                channel,
                status,
                requestedAt,
                completedAt,
                channelRefundNo,
                view.isBackOffice() ? initiatorType : null,
                view == OrderView.OPS ? Optional.ofNullable(failureReason) : null);
    }
}
