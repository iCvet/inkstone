package com.inkstone.product.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.shop.domain.ShopStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 买家端展示状态判定（api/catalog.md 3.1，自上而下取第一条命中）与可购买口径（3.3）。 */
class ProductDisplayStatusTest {

    @ParameterizedTest(name = "{0} / {1} / 店铺 {2} / 有库存 {3} → {4}")
    @CsvSource({
        // 1 不存在、已删除、草稿
        ",,,false,NOT_FOUND",
        "DELETED,UNIQUE,OPEN,false,NOT_FOUND",
        "DRAFT,STANDARD,OPEN,true,NOT_FOUND",
        "DELETED,UNIQUE,FROZEN,false,NOT_FOUND",
        // 2 店铺冻结或下架（含违规下架）
        "ON_SALE,UNIQUE,FROZEN,true,OFF_SHELF",
        "OFF_SHELF,STANDARD,OPEN,true,OFF_SHELF",
        "VIOLATION_OFF,UNIQUE,OPEN,true,OFF_SHELF",
        "SOLD,UNIQUE,FROZEN,false,OFF_SHELF",
        // 3 已售出
        "SOLD,UNIQUE,OPEN,false,SOLD",
        // 4 已锁定
        "LOCKED,UNIQUE,OPEN,false,LOCKED",
        // 5 标准品全部 SKU 售罄
        "ON_SALE,STANDARD,OPEN,false,SOLD_OUT",
        // 6 在售
        "ON_SALE,STANDARD,OPEN,true,ON_SALE",
        "ON_SALE,UNIQUE,OPEN,true,ON_SALE"
    })
    void resolve(
            ProductStatus status,
            ProductType type,
            ShopStatus shopStatus,
            boolean hasStock,
            ProductDisplayStatus expected) {
        assertThat(ProductDisplayStatus.resolve(status, type, shopStatus, hasStock))
                .isEqualTo(expected);
    }

    @Test
    @DisplayName("列表范围：在售、已被拍下、已售罄；只有在售可购买")
    void listedAndPurchasable() {
        assertThat(ProductDisplayStatus.values())
                .filteredOn(ProductDisplayStatus::isListed)
                .containsExactlyInAnyOrder(
                        ProductDisplayStatus.ON_SALE, ProductDisplayStatus.LOCKED, ProductDisplayStatus.SOLD_OUT);
        assertThat(ProductDisplayStatus.values())
                .filteredOn(ProductDisplayStatus::isPurchasable)
                .containsExactly(ProductDisplayStatus.ON_SALE);
        assertThat(ProductDisplayStatus.LOCKED.label()).isEqualTo("已被拍下");
    }
}
