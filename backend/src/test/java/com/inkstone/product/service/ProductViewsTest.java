package com.inkstone.product.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.product.domain.Product;
import com.inkstone.product.domain.ProductStatus;
import com.inkstone.product.domain.ProductType;
import com.inkstone.product.dto.merchant.ProductActions;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** 商家端可用操作（api/product.md 4.2 {@code actions}）与顶部提示（API-071 {@code top_notice}）。 */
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
    @DisplayName("店铺冻结：全部写操作为 false；只为该状态存在的操作给原因，业务原因优先，其余「店铺已冻结」，另加 edit 键")
    void frozenShopActions() {
        assertThat(ProductViews.actions(ProductStatus.ON_SALE, false, true))
                .isEqualTo(new ProductActions(
                        false,
                        false,
                        false,
                        false,
                        false,
                        Map.of("edit", "店铺已冻结", "delist", "店铺已冻结", "delete", "在售商品不能删除，需先下架")));
        assertThat(ProductViews.actions(ProductStatus.DRAFT, false, true))
                .as("草稿没有「下架」：不给 delist 键")
                .isEqualTo(new ProductActions(
                        false,
                        false,
                        false,
                        false,
                        false,
                        Map.of("edit", "店铺已冻结", "list", "店铺已冻结", "delete", "店铺已冻结")));
        assertThat(ProductViews.actions(ProductStatus.OFF_SHELF, true, true))
                .isEqualTo(new ProductActions(
                        false,
                        false,
                        false,
                        false,
                        false,
                        Map.of("edit", "店铺已冻结", "list", "店铺已冻结", "delete", "已产生订单的商品不能删除")));
        assertThat(ProductViews.actions(ProductStatus.VIOLATION_OFF, true, true))
                .isEqualTo(new ProductActions(
                        false,
                        false,
                        false,
                        false,
                        false,
                        Map.of(
                                "edit", "店铺已冻结",
                                "list", "违规下架的商品需平台解除后才能上架",
                                "delete", "违规下架的商品不能删除")));
        assertThat(ProductViews.actions(ProductStatus.LOCKED, true, true))
                .as("已锁定仍只能改描述；没有「上架」")
                .isEqualTo(new ProductActions(
                        false,
                        true,
                        false,
                        false,
                        false,
                        Map.of("edit", "店铺已冻结", "delist", "商品已被拍下，无法修改", "delete", "商品已被拍下，无法修改")));
    }

    @Test
    @DisplayName("非冻结时没有 edit 键；该状态没有的操作（「—」）不给原因")
    void reasonsOnlyForExistingActions() {
        assertThat(ProductViews.actions(ProductStatus.DRAFT, false, false))
                .isEqualTo(new ProductActions(true, false, true, false, true, Map.of()));
        assertThat(ProductViews.actions(ProductStatus.ON_SALE, false, false).disabledReasons())
                .containsOnlyKeys("delete");
    }

    @ParameterizedTest(name = "{0}（产生过订单：{1}）")
    @MethodSource("topNotices")
    @DisplayName("API-071 top_notice 按状态（PG-111 定稿文字）")
    void topNoticeByStatus(ProductStatus status, boolean everOrdered, String expected) {
        Product product = new Product();
        product.setProductType(ProductType.UNIQUE);
        product.setStatus(status);
        product.setIsEverOrdered(everOrdered);
        product.setViolationReason("商品描述含「宋代古砚」字样");

        assertThat(ProductViews.topNotice(product)).isEqualTo(expected);
    }

    static Stream<Arguments> topNotices() {
        return Stream.of(
                Arguments.of(ProductStatus.DRAFT, false, null),
                Arguments.of(ProductStatus.ON_SALE, false, "改价保存后立即生效；已提交的订单仍按下单时的价格"),
                Arguments.of(
                        ProductStatus.LOCKED, true, "商品已被拍下，无法修改：价格、图片、类目属性等不可编辑，「下架」不可用；只能修改商品描述。买家付款超时或取消后恢复「在售」。"),
                Arguments.of(ProductStatus.SOLD, true, "已售出：只能修改商品描述；订单中保存的是下单时的商品快照，修改不影响已有订单。"),
                Arguments.of(ProductStatus.OFF_SHELF, false, "已下架：可以修改全部字段并重新上架。"),
                Arguments.of(ProductStatus.OFF_SHELF, true, "已下架：可以修改全部字段并重新上架。请确认实物在手后再重新上架。"),
                Arguments.of(ProductStatus.VIOLATION_OFF, true, "可以修改内容并保存；违规下架的商品需平台解除后才能上架"));
    }
}
