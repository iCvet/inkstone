package com.inkstone.trade.dto;

import com.inkstone.product.domain.ProductType;
import java.math.BigDecimal;

/** 订单摘要中的商品（api/trade.md 4.2 {@code items}：{@link OrderItemSnapshot} 的子集）。 */
public record OrderItemBrief(
        Long orderItemId,
        Long productId,
        ProductType productType,
        String productName,
        String mainImageUrl,
        String specText,
        int quantity,
        BigDecimal unitPrice) {}
