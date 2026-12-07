package com.inkstone.product.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.inkstone.common.web.ViewShaped;
import com.inkstone.product.domain.ProductDisplayStatus;
import com.inkstone.product.domain.ProductStatus;

/**
 * 商品实时状态（api/catalog.md 3.1）：由 product 的 service 按「商品状态 + 店铺状态 + SKU 库存」在请求时计算，不落库。
 *
 * @param productStatus 落库状态；**买家端接口不返回此字段**（为 null 时不输出），商家端 / 内部使用
 */
@ViewShaped
public record ProductLiveState(
        Long productId,
        @JsonInclude(JsonInclude.Include.NON_NULL) ProductStatus productStatus,
        ProductDisplayStatus displayStatus) {

    /** 买家端形式（不含落库状态）。 */
    public static ProductLiveState forBuyer(Long productId, ProductDisplayStatus displayStatus) {
        return new ProductLiveState(productId, null, displayStatus);
    }

    /** 商家端 / 内部形式（含落库状态）。 */
    public static ProductLiveState forBackOffice(
            Long productId, ProductStatus productStatus, ProductDisplayStatus displayStatus) {
        return new ProductLiveState(productId, productStatus, displayStatus);
    }

    @JsonProperty("display_label")
    public String displayLabel() {
        return displayStatus.label();
    }

    @JsonProperty("is_listed")
    public Boolean isListed() {
        return displayStatus.isListed();
    }

    @JsonProperty("is_purchasable")
    public Boolean isPurchasable() {
        return displayStatus.isPurchasable();
    }
}
