package com.inkstone.settlement.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.inkstone.settlement.domain.SettlementSelectDisabledReason;
import com.inkstone.settlement.domain.SettlementStatus;
import com.inkstone.settlement.domain.SettlementStatusNote;
import com.inkstone.shop.domain.ShopStatus;
import com.inkstone.shop.dto.ShopBrief;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 结算记录列表项（api/settlement.md 4.2）。
 *
 * @param generatedAt 生成时间 = 订单完成时间
 * @param productSummary 订单快照商品名（标准品附「（规格）× 件数」，多件时「等 N 种」）
 * @param refundedAmount 已退款（正数）
 * @param commissionRate 佣金比例，如 5.00
 * @param settleableAt 预计可结算时间 = 售后截止时刻
 * @param canSelect 运营端：可结算且店铺营业中；商家端恒为 false
 */
public record SettlementRecordItem(
        String recordNo,
        OffsetDateTime generatedAt,
        String orderNo,
        Shop shop,
        String productSummary,
        BigDecimal paidAmount,
        BigDecimal refundedAmount,
        BigDecimal settleBaseAmount,
        BigDecimal commissionRate,
        BigDecimal commissionAmount,
        BigDecimal merchantAmount,
        SettlementStatus status,
        SettlementStatusNote statusNote,
        OffsetDateTime settleableAt,
        OffsetDateTime settledAt,
        String batchNo,
        Boolean canSelect,
        SettlementSelectDisabledReason selectDisabledReason) {

    /** {@code ShopBrief} + {@code shop_status}（运营端店铺冻结时显示提示）。 */
    public record Shop(@JsonUnwrapped ShopBrief brief, ShopStatus shopStatus) {}
}
