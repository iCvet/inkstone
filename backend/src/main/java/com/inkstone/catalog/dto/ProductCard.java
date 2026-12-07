package com.inkstone.catalog.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.inkstone.product.domain.ProductCategory;
import com.inkstone.product.domain.ProductDisplayStatus;
import com.inkstone.product.domain.ProductType;
import com.inkstone.shop.dto.ShopBrief;
import com.inkstone.system.dto.FileBrief;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 商品卡片（api/catalog.md 3.4）：列表、搜索、店铺商品、相关在售商品；导购与客服商品卡片复用，价格与状态取展示时的实时数据。
 *
 * @param mainImage 主图 = 排序第一的图片
 * @param price 展示价格（catalog.md 1 节）
 * @param isPriceFrom 是否显示「起」
 */
public record ProductCard(
        Long productId,
        String name,
        ProductType productType,
        ProductCategory category,
        FileBrief mainImage,
        BigDecimal price,
        Boolean isPriceFrom,
        ProductDisplayStatus displayStatus,
        ShopBrief shop,
        OffsetDateTime listedAt) {

    @JsonProperty("display_label")
    public String displayLabel() {
        return displayStatus.label();
    }

    @JsonProperty("is_purchasable")
    public Boolean isPurchasable() {
        return displayStatus.isPurchasable();
    }
}
