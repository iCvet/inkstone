package com.inkstone.product.dto.merchant;

import java.util.List;

/** 规格维度（API-071 {@code specs[]}，标准品）。 */
public record SpecView(Long specId, String name, List<Value> values) {

    public SpecView {
        values = List.copyOf(values);
    }

    /**
     * 规格值。
     *
     * @param isReferenced 是否被待支付 / 待发货 / 已发货订单引用（不能删除）
     */
    public record Value(Long specValueId, String valueName, Boolean isReferenced) {}
}
