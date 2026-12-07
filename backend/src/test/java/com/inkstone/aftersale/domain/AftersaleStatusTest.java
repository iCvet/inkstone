package com.inkstone.aftersale.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 进行中售后集合（database.md 5.12）。 */
class AftersaleStatusTest {

    @Test
    @DisplayName("进行中 = 待商家处理、待买家退货、待商家收货、退款中、退款异常")
    void activeSet() {
        assertThat(AftersaleStatus.ACTIVE)
                .containsExactlyInAnyOrder(
                        AftersaleStatus.PENDING_MERCHANT,
                        AftersaleStatus.PENDING_RETURN,
                        AftersaleStatus.PENDING_RECEIPT,
                        AftersaleStatus.REFUNDING,
                        AftersaleStatus.REFUND_FAILED);
        assertThat(AftersaleStatus.REFUNDED.isActive()).isFalse();
        assertThat(AftersaleStatus.REJECTED.isActive()).isFalse();
        assertThatThrownBy(() -> AftersaleStatus.ACTIVE.add(AftersaleStatus.CLOSED))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
