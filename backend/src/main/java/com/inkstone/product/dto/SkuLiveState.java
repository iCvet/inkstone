package com.inkstone.product.dto;

import com.inkstone.system.dto.FileBrief;
import java.math.BigDecimal;
import java.util.List;

/**
 * SKU 实时状态（api/catalog.md 3.2），由 product 在请求时计算。
 *
 * @param specValueIds 规格值 ID 组合（0～2 个；孤品与无规格标准品为空数组）
 * @param specText 规格文字，维度以「 / 」连接；无规格为空串
 * @param stock 当前可售库存（孤品：在售 1，其余 0）
 * @param stockHint 「仅剩 N 件」/「有货」/「已售罄」（REQ-009 规则 5）
 * @param maxBuyQty {@code min(stock, 99)}；孤品固定 1
 * @param image 规格图；没有为 null
 */
public record SkuLiveState(
        Long skuId,
        List<Long> specValueIds,
        String specText,
        BigDecimal price,
        int stock,
        Boolean isSoldOut,
        String stockHint,
        int maxBuyQty,
        FileBrief image) {}
