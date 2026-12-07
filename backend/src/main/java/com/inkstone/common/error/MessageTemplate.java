package com.inkstone.common.error;

import com.inkstone.common.time.BeijingTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 错误文案模板（api.md 2.1、coding-standards 4.1.1 规则 3）：{@code {占位符}} 用 data 中同名键的值替换。
 */
final class MessageTemplate {

    private static final Pattern PLACEHOLDER = Pattern.compile("[{]([A-Za-z0-9_]+)[}]");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private MessageTemplate() {}

    /** 模板中的占位符名，按首次出现顺序。 */
    static Set<String> placeholders(String template) {
        Set<String> names = new LinkedHashSet<>();
        Matcher matcher = PLACEHOLDER.matcher(template);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return Collections.unmodifiableSet(names);
    }

    /** 用 data 中同名键替换占位符；data 中没有的占位符原样保留。 */
    static String render(String template, Map<String, Object> data) {
        if (data.isEmpty()) {
            return template;
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            String replacement = data.containsKey(name) ? format(data.get(name)) : matcher.group();
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /** 与 JSON 输出一致：金额 2 位小数；时刻按北京时间 yyyy-MM-dd HH:mm:ss；其余 String.valueOf。 */
    static String format(Object value) {
        if (value instanceof BigDecimal amount) {
            return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
        }
        if (value instanceof OffsetDateTime time) {
            return time.atZoneSameInstant(BeijingTime.ZONE).format(DATE_TIME);
        }
        return String.valueOf(value);
    }
}
