package com.inkstone.product.dto.merchant;

import com.inkstone.shop.domain.ShopStatus;
import java.util.List;
import java.util.Map;

/**
 * API-070 商品列表：页码分页结构（api.md 1.5）另加 {@code status_counts} 与 {@code shop_status}。
 *
 * @param statusCounts 各状态商品数，键为 {@code ALL} 与 {@code DRAFT}、{@code ON_SALE}、{@code LOCKED}、{@code SOLD}、
 *     {@code OFF_SHELF}、{@code VIOLATION_OFF}（不含已删除）
 */
public record MerchantProductPage(
        List<MerchantProductRow> items,
        long total,
        int page,
        int pageSize,
        Map<String, Long> statusCounts,
        ShopStatus shopStatus) {

    public MerchantProductPage {
        items = List.copyOf(items);
    }
}
