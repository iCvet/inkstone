package com.inkstone.payment.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkstone.common.web.ViewShaped;
import com.inkstone.payment.domain.PayChannel;
import com.inkstone.payment.domain.ReturnBackReason;
import com.inkstone.payment.domain.ReturnBackStatus;
import com.inkstone.trade.port.OrderView;
import com.inkstone.trade.port.OrderViewBlock;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 异常款项退回（api/payment.md 4.2，订单详情 {@code return_backs[]}）。视图外的字段为 null，不输出。
 *
 * @param amount 退回金额 = 该笔到账全额
 * @param buyerStatus 买家可见状态：退回中或退回失败都为 {@code RETURNING}
 * @param returnedAt 退回成功时间
 * @param returnNo 退回单号（运营）
 * @param status 实际状态（运营）
 * @param payNo 到账的支付单号（运营）
 */
@ViewShaped
public record ReturnBackBrief(
        ReturnBackReason reason,
        BigDecimal amount,
        ReturnBackStatus buyerStatus,
        PayChannel channel,
        OffsetDateTime returnedAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) String returnNo,
        @JsonInclude(JsonInclude.Include.NON_NULL) ReturnBackStatus status,
        @JsonInclude(JsonInclude.Include.NON_NULL) String payNo)
        implements OrderViewBlock.ReturnBack {

    /** 按视图取舍字段；买家可见状态不区分「退回失败」。 */
    public static ReturnBackBrief of(
            OrderView view,
            ReturnBackReason reason,
            BigDecimal amount,
            ReturnBackStatus status,
            PayChannel channel,
            OffsetDateTime returnedAt,
            String returnNo,
            String payNo) {
        boolean ops = view == OrderView.OPS;
        ReturnBackStatus buyerStatus = status == ReturnBackStatus.FAILED ? ReturnBackStatus.RETURNING : status;
        return new ReturnBackBrief(
                reason,
                amount,
                buyerStatus,
                channel,
                returnedAt,
                ops ? returnNo : null,
                ops ? status : null,
                ops ? payNo : null);
    }
}
