package com.inkstone.product.domain;

import com.inkstone.common.dict.DictEnum;
import com.inkstone.shop.domain.ShopStatus;

/**
 * 买家端展示状态（api/catalog.md 3.1 {@code display_status}，database.md 5.18 派生状态，不落库）。
 *
 * <p>商品「可购买」当且仅当 {@link #ON_SALE}（catalog.md 3.3）；SKU 级可购买另要求该 SKU 可售库存 &gt; 0。
 */
public enum ProductDisplayStatus implements DictEnum {
    NOT_FOUND("商品不存在", false),
    OFF_SHELF("已下架", false),
    SOLD("已售出", false),
    LOCKED("已被拍下", true),
    SOLD_OUT("已售罄", true),
    ON_SALE("在售", true);

    private final String label;
    private final boolean listed;

    ProductDisplayStatus(String label, boolean listed) {
        this.label = label;
        this.listed = listed;
    }

    /** {@code display_label}。 */
    @Override
    public String label() {
        return label;
    }

    /** 是否属于列表范围（首页、类目、搜索、店铺商品）。 */
    public boolean isListed() {
        return listed;
    }

    /** 是否可购买（catalog.md 3.3）。 */
    public boolean isPurchasable() {
        return this == ON_SALE;
    }

    /**
     * 按 catalog.md 3.1 判定表自上而下取第一条命中。
     *
     * @param status 商品落库状态；商品不存在时为 null
     * @param productType 商品类型；商品不存在时可为 null
     * @param shopStatus 店铺状态；商品不存在时可为 null
     * @param hasStock 是否至少一个 SKU 可售库存 &gt; 0（只对在售标准品有意义）
     */
    public static ProductDisplayStatus resolve(
            ProductStatus status, ProductType productType, ShopStatus shopStatus, boolean hasStock) {
        if (status == null || status == ProductStatus.DELETED || status == ProductStatus.DRAFT) {
            return NOT_FOUND;
        }
        if (shopStatus == ShopStatus.FROZEN
                || status == ProductStatus.OFF_SHELF
                || status == ProductStatus.VIOLATION_OFF) {
            return OFF_SHELF;
        }
        return switch (status) {
            case SOLD -> SOLD;
            case LOCKED -> LOCKED;
            case ON_SALE -> productType == ProductType.STANDARD && !hasStock ? SOLD_OUT : ON_SALE;
            default -> throw new IllegalStateException("未覆盖的商品状态：" + status);
        };
    }
}
