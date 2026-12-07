package com.inkstone.trade.dto;

import com.inkstone.shop.dto.ShopBrief;
import com.inkstone.trade.domain.CancelReason;
import com.inkstone.trade.domain.CompleteMethod;
import com.inkstone.trade.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 订单摘要中除 {@code items} 外的字段（api/trade.md 4.2）。{@link OrderSummary} 与 {@link OrderDetail} 展开引用，二者的 {@code items}
 * 形态不同（子集 / 完整快照），所以单独成结构。
 *
 * @param itemCount 商品件数合计
 * @param payableAmount 应付金额（= 实付金额）
 * @param refundedAmount 订单累计已退款
 * @param autoConfirmAt 自动确认收货时刻（已发货时；暂停期间为暂停前的值）
 * @param aftersaleDeadline 售后截止时刻（已完成时）
 * @param activeAftersaleNo 最近一个进行中售后单号
 */
public record OrderHeader(
        String orderNo,
        OrderStatus status,
        OffsetDateTime createdAt,
        ShopBrief shop,
        int itemCount,
        BigDecimal payableAmount,
        BigDecimal refundedAmount,
        OffsetDateTime payDeadline,
        OffsetDateTime paidAt,
        OffsetDateTime shippedAt,
        OffsetDateTime completedAt,
        OffsetDateTime cancelledAt,
        OffsetDateTime closedAt,
        CompleteMethod completeMethod,
        CancelReason cancelReason,
        OffsetDateTime autoConfirmAt,
        Boolean isAutoConfirmPaused,
        OffsetDateTime aftersaleDeadline,
        Boolean hasActiveAftersale,
        String activeAftersaleNo) {}
