package com.inkstone.product.domain;

import static com.inkstone.product.domain.MerchantProductAction.DELETE;
import static com.inkstone.product.domain.MerchantProductAction.DELIST;
import static com.inkstone.product.domain.MerchantProductAction.EDIT;
import static com.inkstone.product.domain.MerchantProductAction.EDIT_DESCRIPTION;
import static com.inkstone.product.domain.MerchantProductAction.LIST;
import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.error.ErrorCode;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

/** 商家写操作的状态表（api/product.md 1 节）：逐状态、逐操作断言放行或错误码。 */
class MerchantProductRulesTest {

    /** 1 节状态表（从未产生订单）；null 表示可以。 */
    static Stream<Arguments> table() {
        return Stream.of(
                row(ProductStatus.DRAFT, null, null, null, ErrorCode.PRODUCT_STATUS_CHANGED, null),
                row(
                        ProductStatus.ON_SALE,
                        null,
                        null,
                        ErrorCode.PRODUCT_STATUS_CHANGED,
                        null,
                        ErrorCode.PRODUCT_ON_SALE_NOT_DELETABLE),
                row(
                        ProductStatus.LOCKED,
                        ErrorCode.PRODUCT_LOCKED_NOT_EDITABLE,
                        null,
                        ErrorCode.PRODUCT_STATUS_CHANGED,
                        ErrorCode.PRODUCT_LOCKED_NOT_DELISTABLE,
                        ErrorCode.PRODUCT_LOCKED_NOT_EDITABLE),
                row(
                        ProductStatus.SOLD,
                        ErrorCode.PRODUCT_SOLD_DESCRIPTION_ONLY,
                        null,
                        ErrorCode.PRODUCT_SOLD_DESCRIPTION_ONLY,
                        ErrorCode.PRODUCT_SOLD_DESCRIPTION_ONLY,
                        ErrorCode.PRODUCT_SOLD_DESCRIPTION_ONLY),
                row(ProductStatus.OFF_SHELF, null, null, null, ErrorCode.PRODUCT_STATUS_CHANGED, null),
                row(
                        ProductStatus.VIOLATION_OFF,
                        null,
                        null,
                        ErrorCode.PRODUCT_VIOLATION_NOT_LISTABLE,
                        ErrorCode.PRODUCT_STATUS_CHANGED,
                        ErrorCode.PRODUCT_VIOLATION_NOT_DELETABLE),
                row(
                        ProductStatus.DELETED,
                        ErrorCode.PRODUCT_NOT_FOUND,
                        ErrorCode.PRODUCT_NOT_FOUND,
                        ErrorCode.PRODUCT_NOT_FOUND,
                        ErrorCode.PRODUCT_NOT_FOUND,
                        ErrorCode.PRODUCT_NOT_FOUND));
    }

    private static Arguments row(
            ProductStatus status,
            ErrorCode edit,
            ErrorCode description,
            ErrorCode list,
            ErrorCode delist,
            ErrorCode delete) {
        Map<MerchantProductAction, ErrorCode> expected = new EnumMap<>(MerchantProductAction.class);
        expected.put(EDIT, edit);
        expected.put(EDIT_DESCRIPTION, description);
        expected.put(LIST, list);
        expected.put(DELIST, delist);
        expected.put(DELETE, delete);
        return Arguments.of(status, expected);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("table")
    @DisplayName("状态表：每个状态下五种操作的放行或错误码")
    void statusTable(ProductStatus status, Map<MerchantProductAction, ErrorCode> expected) {
        for (MerchantProductAction action : MerchantProductAction.values()) {
            assertThat(MerchantProductRules.denial(status, false, action).orElse(null))
                    .as("%s %s", status, action)
                    .isEqualTo(expected.get(action));
        }
    }

    @Test
    @DisplayName("REQ-008-AC5 已下架且产生过订单 → 删除 12006；其余操作不受是否产生过订单影响")
    void everOrderedOnlyBlocksDeletingOffShelf() {
        assertThat(MerchantProductRules.denial(ProductStatus.OFF_SHELF, true, DELETE))
                .contains(ErrorCode.PRODUCT_ORDERED_NOT_DELETABLE);
        assertThat(MerchantProductRules.denial(ProductStatus.OFF_SHELF, true, LIST))
                .isEmpty();
        assertThat(MerchantProductRules.denial(ProductStatus.OFF_SHELF, true, EDIT))
                .isEmpty();
        assertThat(MerchantProductRules.denial(ProductStatus.DRAFT, true, DELETE))
                .isEmpty();
    }

    @ParameterizedTest
    @EnumSource(ProductStatus.class)
    @DisplayName("放行的上架 / 下架 / 删除都是 4.2.2 中的一条转换")
    void allowedActionsAreTransitions(ProductStatus status) {
        Map<MerchantProductAction, ProductStatus> targets =
                Map.of(LIST, ProductStatus.ON_SALE, DELIST, ProductStatus.OFF_SHELF, DELETE, ProductStatus.DELETED);
        targets.forEach((action, target) -> {
            if (MerchantProductRules.denial(status, false, action).isEmpty()) {
                assertThat(ProductStatus.canTransit(status, target))
                        .as("%s %s", status, action)
                        .isTrue();
            }
        });
    }

    @Test
    @DisplayName("禁用原因：业务规则禁止的给出原因（已锁定下架按 AC3 为「商品已被拍下，无法修改」），本就没有的操作没有原因")
    void disabledReasons() {
        assertThat(MerchantProductRules.disabledReason(ProductStatus.LOCKED, false, DELIST))
                .contains("商品已被拍下，无法修改");
        assertThat(MerchantProductRules.disabledReason(ProductStatus.OFF_SHELF, true, DELETE))
                .contains("已产生订单的商品不能删除");
        assertThat(MerchantProductRules.disabledReason(ProductStatus.VIOLATION_OFF, false, LIST))
                .contains("违规下架的商品需平台解除后才能上架");
        assertThat(MerchantProductRules.disabledReason(ProductStatus.ON_SALE, false, DELETE))
                .contains("在售商品不能删除，需先下架");
        assertThat(MerchantProductRules.disabledReason(ProductStatus.ON_SALE, false, LIST))
                .isEmpty();
        assertThat(MerchantProductRules.disabledReason(ProductStatus.DRAFT, false, DELIST))
                .isEmpty();
    }

    @Test
    @DisplayName("已锁定、已售出只能改描述")
    void editableScope() {
        assertThat(EditableScope.of(ProductStatus.LOCKED)).isEqualTo(EditableScope.DESCRIPTION_ONLY);
        assertThat(EditableScope.of(ProductStatus.SOLD)).isEqualTo(EditableScope.DESCRIPTION_ONLY);
        for (ProductStatus status : new ProductStatus[] {
            ProductStatus.DRAFT, ProductStatus.ON_SALE, ProductStatus.OFF_SHELF, ProductStatus.VIOLATION_OFF
        }) {
            assertThat(EditableScope.of(status)).as("%s", status).isEqualTo(EditableScope.ALL);
        }
    }

    @Test
    @DisplayName("操作是否存在（状态表中不是「—」）：可执行或被业务规则禁止的为存在；12409 与已删除为不存在")
    void existence() {
        assertThat(MerchantProductRules.exists(ProductStatus.DRAFT, false, DELIST))
                .isFalse();
        assertThat(MerchantProductRules.exists(ProductStatus.LOCKED, true, LIST))
                .isFalse();
        assertThat(MerchantProductRules.exists(ProductStatus.VIOLATION_OFF, true, DELIST))
                .isFalse();
        assertThat(MerchantProductRules.exists(ProductStatus.DELETED, false, EDIT_DESCRIPTION))
                .isFalse();
        assertThat(MerchantProductRules.exists(ProductStatus.DRAFT, false, LIST))
                .isTrue();
        assertThat(MerchantProductRules.exists(ProductStatus.ON_SALE, false, DELETE))
                .isTrue();
        assertThat(MerchantProductRules.exists(ProductStatus.LOCKED, true, DELIST))
                .isTrue();
        assertThat(MerchantProductRules.exists(ProductStatus.SOLD, true, EDIT)).isTrue();
    }
}
