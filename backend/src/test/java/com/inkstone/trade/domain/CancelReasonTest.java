package com.inkstone.trade.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 取消原因：买家白名单与三端展示（database.md 5.9、ux-spec 5.7.1）。 */
class CancelReasonTest {

    @Test
    @DisplayName("REQ-029-AC6 买家取消接口只接受前 3 个编码")
    void buyerWhitelist() {
        assertThat(CancelReason.values())
                .filteredOn(CancelReason::isBuyerSelectable)
                .containsExactly(
                        CancelReason.BUYER_NOT_WANTED, CancelReason.BUYER_WRONG_INFO, CancelReason.BUYER_OTHER);
    }

    @Test
    @DisplayName("买家端系统取消后两项都显示「商品已下架」，商家端区分")
    void labels() {
        assertThat(CancelReason.SYSTEM_SHOP_FROZEN.extra())
                .containsEntry("buyer_label", "商品已下架")
                .containsEntry("merchant_label", "系统取消 · 店铺冻结");
        assertThat(CancelReason.SYSTEM_PRODUCT_VIOLATION.label()).isEqualTo("系统取消 · 商品违规下架");
    }

    @Test
    @DisplayName("七天无理由快照：孤品 0 → NOT_SUPPORTED，标准品 1 → SUPPORTED")
    void sevenDayReturn() {
        assertThat(SevenDayReturn.of(true)).isEqualTo(SevenDayReturn.SUPPORTED);
        assertThat(SevenDayReturn.of(false)).isEqualTo(SevenDayReturn.NOT_SUPPORTED);
    }
}
