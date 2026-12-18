package com.inkstone.product.dto.merchant;

import com.inkstone.product.domain.ProductType;

/** 七天无理由（API-071 {@code seven_day_return}，只读）：由商品类型决定，孤品不支持、标准品支持（REQ-008 规则 7、AC6）。 */
public record SevenDayReturn(Boolean isSupported, String label) {

    public static SevenDayReturn of(ProductType type) {
        return type == ProductType.UNIQUE ? new SevenDayReturn(false, "不支持") : new SevenDayReturn(true, "支持");
    }
}
