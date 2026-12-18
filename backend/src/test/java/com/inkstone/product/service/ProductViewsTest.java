package com.inkstone.product.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.product.domain.ProductStatus;
import com.inkstone.product.dto.merchant.ProductActions;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 商家端可用操作（api/product.md 4.2 {@code actions}）。 */
class ProductViewsTest {

    @Test
    @DisplayName("REQ-008-AC3 已锁定：可编辑描述，不能上架 / 下架 / 删除，下架原因「商品已被拍下，无法修改」")
    void lockedActions() {
        assertThat(ProductViews.actions(ProductStatus.LOCKED, true, false))
                .isEqualTo(new ProductActions(
                        true, true, false, false, false, Map.of("delist", "商品已被拍下，无法修改", "delete", "商品已被拍下，无法修改")));
    }

    @Test
    @DisplayName("REQ-008-AC5 已下架且产生过订单：可上架，删除原因「已产生订单的商品不能删除」")
    void offShelfEverOrderedActions() {
        assertThat(ProductViews.actions(ProductStatus.OFF_SHELF, true, false))
                .isEqualTo(new ProductActions(true, false, true, false, false, Map.of("delete", "已产生订单的商品不能删除")));
        assertThat(ProductViews.actions(ProductStatus.OFF_SHELF, false, false))
                .isEqualTo(new ProductActions(true, false, true, false, true, Map.of()));
    }

    @Test
    @DisplayName("店铺冻结：全部写操作为 false，原因「店铺已冻结」")
    void frozenShopActions() {
        assertThat(ProductViews.actions(ProductStatus.ON_SALE, false, true))
                .isEqualTo(new ProductActions(
                        false,
                        false,
                        false,
                        false,
                        false,
                        Map.of("list", "店铺已冻结", "delete", "店铺已冻结", "delist", "店铺已冻结")));
    }
}
