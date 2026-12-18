package com.inkstone.product.dto.merchant;

import com.inkstone.common.dict.ProductCategory;
import com.inkstone.product.domain.ProductStatus;
import com.inkstone.product.domain.ProductType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 商家端商品行（api/product.md 4.2 {@code MerchantProductRow}，API-070 列表项）。
 *
 * @param mainImage 主图；没有实物图为 null
 * @param price 孤品价格；标准品为最低价（{@code is_price_from = true}）；没有 SKU 为 null
 * @param relistHint 孤品「已下架」且产生过订单时的提示，其余为 null
 */
public record MerchantProductRow(
        Long productId,
        String name,
        ProductType productType,
        ProductCategory category,
        MainImage mainImage,
        BigDecimal price,
        Boolean isPriceFrom,
        StockSummary stockSummary,
        ProductStatus status,
        String statusLabel,
        Boolean isSoldOut,
        String violationReason,
        OffsetDateTime violationAt,
        Boolean isEverOrdered,
        String relistHint,
        ProductActions actions,
        OffsetDateTime updatedAt) {

    /** 主图：{@code thumb_small_url} 为 400px 宽缩略图。 */
    public record MainImage(Long fileId, String thumbSmallUrl) {}

    /** 库存摘要：孤品 {@code {1, 1, true}}；标准品为各 SKU 库存合计与 SKU 数。 */
    public record StockSummary(Integer total, Integer skuCount, Boolean isFixed) {}
}
