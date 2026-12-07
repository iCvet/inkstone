package com.inkstone.aftersale.dto;

import com.inkstone.aftersale.domain.AftersaleDeadlineType;
import com.inkstone.aftersale.domain.AftersaleReason;
import com.inkstone.aftersale.domain.AftersaleStatus;
import com.inkstone.aftersale.domain.AftersaleType;
import com.inkstone.product.domain.ProductType;
import com.inkstone.shop.dto.ShopBrief;
import com.inkstone.trade.port.OrderViewBlock;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 售后摘要（api/aftersale.md 4.1）：订单详情 {@code aftersales[]}、售后列表、导购售后卡片、监管列表。结构先行定义，S2 填充。
 *
 * @param isBeforeShipment 发货前退款
 * @param refundQty 标准品发货前退款件数；其他为 null
 * @param refundAmount 申请退款金额（= 退款金额）
 * @param currentDeadlineType 当前阶段截止类型；其他状态为 null
 * @param finishedAt 终态时刻
 * @param applySeq 该订单商品第 n 次申请（派生，不落库）
 */
public record AftersaleSummary(
        String aftersaleNo,
        String orderNo,
        Long orderItemId,
        ShopBrief shop,
        Product product,
        AftersaleType aftersaleType,
        AftersaleReason reason,
        Boolean isBeforeShipment,
        Integer refundQty,
        BigDecimal refundAmount,
        AftersaleStatus status,
        AftersaleDeadlineType currentDeadlineType,
        OffsetDateTime currentDeadline,
        OffsetDateTime appliedAt,
        OffsetDateTime finishedAt,
        int applySeq)
        implements OrderViewBlock.Aftersale {

    /** 订单商品快照子集。 */
    public record Product(
            Long productId, ProductType productType, String productName, String mainImageUrl, String specText) {}
}
