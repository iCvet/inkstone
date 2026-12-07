package com.inkstone.common.money;

import java.util.regex.Pattern;

/** 请求金额的格式规则（api.md 1.7）：最多 10 位整数、最多 2 位小数、无符号、非科学计数法。 */
public final class MoneyInputs {

    public static final Pattern PATTERN = Pattern.compile("^\\d{1,10}(\\.\\d{1,2})?$");

    private MoneyInputs() {}
}
