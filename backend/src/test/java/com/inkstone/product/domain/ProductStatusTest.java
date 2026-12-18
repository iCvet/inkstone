package com.inkstone.product.domain;

import static com.inkstone.product.domain.ProductStatus.DELETED;
import static com.inkstone.product.domain.ProductStatus.DRAFT;
import static com.inkstone.product.domain.ProductStatus.LOCKED;
import static com.inkstone.product.domain.ProductStatus.OFF_SHELF;
import static com.inkstone.product.domain.ProductStatus.ON_SALE;
import static com.inkstone.product.domain.ProductStatus.SOLD;
import static com.inkstone.product.domain.ProductStatus.VIOLATION_OFF;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** 商品状态转换表（PRD 4.2.2）：全部 7 × 7 种组合逐一断言允许 / 不允许。 */
class ProductStatusTest {

    /** PRD 4.2.2 状态图中的全部转换。 */
    private static final Set<List<ProductStatus>> ALLOWED = Set.of(
            List.of(DRAFT, ON_SALE),
            List.of(DRAFT, DELETED),
            List.of(ON_SALE, OFF_SHELF),
            List.of(OFF_SHELF, ON_SALE),
            List.of(OFF_SHELF, DELETED),
            List.of(ON_SALE, LOCKED),
            List.of(LOCKED, ON_SALE),
            List.of(LOCKED, SOLD),
            List.of(SOLD, ON_SALE),
            List.of(SOLD, OFF_SHELF),
            List.of(ON_SALE, VIOLATION_OFF),
            List.of(OFF_SHELF, VIOLATION_OFF),
            List.of(LOCKED, VIOLATION_OFF),
            List.of(SOLD, VIOLATION_OFF),
            List.of(VIOLATION_OFF, OFF_SHELF),
            List.of(VIOLATION_OFF, SOLD));

    static Stream<Arguments> allPairs() {
        List<Arguments> pairs = new ArrayList<>();
        for (ProductStatus from : ProductStatus.values()) {
            for (ProductStatus to : ProductStatus.values()) {
                pairs.add(Arguments.of(from, to, ALLOWED.contains(List.of(from, to))));
            }
        }
        return pairs.stream();
    }

    @ParameterizedTest(name = "{0} → {1}：{2}")
    @MethodSource("allPairs")
    @DisplayName("每种转换按 4.2.2 允许或拒绝；已删除为终态，同状态不算转换")
    void transitions(ProductStatus from, ProductStatus to, boolean allowed) {
        assertThat(ProductStatus.canTransit(from, to)).isEqualTo(allowed);
    }
}
