package com.inkstone.common.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTest {

    @Test
    @DisplayName("REQ-036 规则 3（coding-standards 8.3-10）佣金四舍五入到分：333.33 × 5% = 16.67，商家应得 316.66")
    void commissionRoundsHalfUpToCents() {
        BigDecimal base = new BigDecimal("333.33");
        BigDecimal rate = new BigDecimal("5.00");

        assertThat(Money.commission(base, rate)).isEqualByComparingTo("16.67").hasScaleOf(2);
        assertThat(Money.afterCommission(base, rate)).isEqualTo(new BigDecimal("316.66"));
    }

    @ParameterizedTest(name = "{0} × {1}% = {2}，应得 {3}")
    @CsvSource({
        "0.10, 5.00, 0.01, 0.09", // 0.005 进位
        "0.09, 5.00, 0.00, 0.09", // 0.0045 舍去
        "6800.00, 5.00, 340.00, 6460.00",
        "6800, 5, 340.00, 6460.00", // 入参小数位不足时结果仍为 2 位
        "100.00, 0.00, 0.00, 100.00",
        "0.00, 5.00, 0.00, 0.00",
        "999999.99, 12.50, 125000.00, 874999.99" // 124999.99875 进位
    })
    @DisplayName("佣金 HALF_UP 到分，应得 = 基数 − 佣金，结果固定 2 位小数")
    void commissionCases(String base, String rate, String commission, String net) {
        assertThat(Money.commission(new BigDecimal(base), new BigDecimal(rate))).isEqualTo(new BigDecimal(commission));
        assertThat(Money.afterCommission(new BigDecimal(base), new BigDecimal(rate)))
                .isEqualTo(new BigDecimal(net));
    }

    @Test
    @DisplayName("应得的结算基数最多 2 位小数，超出时给出明确的参数错误（CR-T-006 建议 11）")
    void afterCommissionRejectsMoreThanTwoDecimals() {
        assertThatThrownBy(() -> Money.afterCommission(new BigDecimal("333.335"), new BigDecimal("5.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 2 decimal places");
        assertThat(Money.afterCommission(new BigDecimal("333.3300"), new BigDecimal("5.00")))
                .isEqualTo(new BigDecimal("316.66"));
    }
}
