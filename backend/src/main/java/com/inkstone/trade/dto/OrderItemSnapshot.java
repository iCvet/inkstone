package com.inkstone.trade.dto;

import com.inkstone.product.domain.ProductType;
import com.inkstone.trade.domain.SevenDayReturn;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 订单商品快照（api/trade.md 4.1）。
 *
 * @param mainImageUrl 主图快照（公开文件地址）
 * @param specText 规格文字快照；孤品为 null
 * @param itemAmount 该商品实付金额（单价 × 件数）
 * @param uniqueConfirmation 孤品确认记录；标准品为 null
 * @param refundedAmount 该商品已退款金额（无则 0）
 * @param refundedQty 发货前退款成功的件数
 */
public record OrderItemSnapshot(
        Long orderItemId,
        Long productId,
        Long skuId,
        ProductType productType,
        String productName,
        String mainImageUrl,
        String specText,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal itemAmount,
        SevenDayReturn sevenDayReturn,
        UniqueConfirmation uniqueConfirmation,
        BigDecimal refundedAmount,
        int refundedQty) {

    /**
     * 孤品确认记录（REQ-026 规则 8、REQ-030-AC4）。
     *
     * @param confirmedAt 提交订单时刻
     */
    public record UniqueConfirmation(String text, OffsetDateTime confirmedAt) {

        /** 固定确认文字。 */
        public static final String TEXT = "我已知晓并确认：该商品不支持七天无理由退货";

        public static UniqueConfirmation at(OffsetDateTime confirmedAt) {
            return new UniqueConfirmation(TEXT, confirmedAt);
        }
    }

    /** 订单摘要中的子集。 */
    public OrderItemBrief brief() {
        return new OrderItemBrief(
                orderItemId, productId, productType, productName, mainImageUrl, specText, quantity, unitPrice);
    }
}
