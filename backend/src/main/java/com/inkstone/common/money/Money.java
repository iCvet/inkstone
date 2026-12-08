package com.inkstone.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * 金额计算（ADR-012、coding-standards 7.1「金额」）：金额为元、2 位小数的 {@link BigDecimal}；比例为百分数（{@code 5.00} 表示
 * 5%，database.md 1.2 {@code _rate}）。
 */
public final class Money {

    /** 金额小数位。 */
    public static final int SCALE = 2;

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private Money() {}

    /**
     * 佣金 = 结算基数 × 佣金比例，四舍五入到分（REQ-036 规则 3：333.33 × 5% = 16.67）。
     *
     * @param base 结算基数（元）
     * @param ratePercent 佣金比例，百分数（5.00 表示 5%）
     */
    public static BigDecimal commission(BigDecimal base, BigDecimal ratePercent) {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(ratePercent, "ratePercent");
        return base.multiply(ratePercent).divide(HUNDRED, SCALE, RoundingMode.HALF_UP);
    }

    /**
     * 商家应得 = 结算基数 − 佣金（REQ-036 规则 3：333.33、5% → 316.66），2 位小数。
     *
     * @param base 结算基数（元），最多 2 位小数（金额入参已按 api.md 1.7 校验）
     * @throws IllegalArgumentException {@code base} 超过 2 位小数（调用方漏了金额校验，是编程错误）
     */
    public static BigDecimal afterCommission(BigDecimal base, BigDecimal ratePercent) {
        Objects.requireNonNull(base, "base");
        if (base.stripTrailingZeros().scale() > SCALE) {
            throw new IllegalArgumentException("base must have at most " + SCALE + " decimal places: " + base);
        }
        return base.subtract(commission(base, ratePercent)).setScale(SCALE, RoundingMode.UNNECESSARY);
    }
}
