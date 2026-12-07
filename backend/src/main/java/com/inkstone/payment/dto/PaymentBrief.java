package com.inkstone.payment.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkstone.common.web.ViewShaped;
import com.inkstone.payment.domain.PayChannel;
import com.inkstone.trade.port.OrderView;
import com.inkstone.trade.port.OrderViewBlock;
import java.time.OffsetDateTime;

/**
 * 支付信息（api/payment.md 4.1，订单详情 {@code payment}）。视图外的字段为 null，不输出。
 *
 * @param payNo 使订单入账的支付单号（商家、运营）
 * @param channelTradeNo 渠道交易号（运营）
 */
@ViewShaped
public record PaymentBrief(
        PayChannel channel,
        OffsetDateTime paidAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) String payNo,
        @JsonInclude(JsonInclude.Include.NON_NULL) String channelTradeNo)
        implements OrderViewBlock.Payment {

    /** 按视图取舍字段。 */
    public static PaymentBrief of(
            OrderView view, PayChannel channel, OffsetDateTime paidAt, String payNo, String channelTradeNo) {
        return new PaymentBrief(
                channel, paidAt, view.isBackOffice() ? payNo : null, view == OrderView.OPS ? channelTradeNo : null);
    }
}
