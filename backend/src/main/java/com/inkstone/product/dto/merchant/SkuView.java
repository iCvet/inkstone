package com.inkstone.product.dto.merchant;

import java.math.BigDecimal;
import java.util.List;

/**
 * SKU（API-071 {@code skus[]}）：孤品为 1 条、无规格；{@code stock} 作为下次保存的 {@code original_stock}。
 *
 * @param specValues 按维度顺序的规格值文字；孤品与无规格为空数组
 * @param isReferenced 是否被待支付 / 待发货 / 已发货订单引用
 */
public record SkuView(
        Long skuId,
        List<String> specValues,
        List<Long> specValueIds,
        BigDecimal price,
        Integer stock,
        Boolean isReferenced) {

    public SkuView {
        specValues = List.copyOf(specValues);
        specValueIds = List.copyOf(specValueIds);
    }
}
