package com.inkstone.common.money;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 出参小数位例外（api.md 1.7「非 2 位小数的例外」、coding-standards 6-8）：{@code BigDecimal} 默认输出 2 位小数字符串，标注本注解的
 * 字段按 {@link #value()} 位输出。例外字段只能是 api.md 1.7 登记的字段（目前只有 {@code cost_amount}，6 位）。
 */
@Documented
@Target({ElementType.FIELD, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface DecimalScale {

    /** 小数位数。 */
    int value();
}
