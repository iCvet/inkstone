package com.inkstone.common.error;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 错误文案模板：{@code {变量名}} 按出现顺序绑定参数（api.md 2.1）。 */
final class MessageTemplate {

    private static final Pattern PLACEHOLDER = Pattern.compile("[{]([A-Za-z0-9_]+)[}]");

    private MessageTemplate() {}

    /** 按占位符出现顺序把参数绑定为「变量名 → 值」；参数不足的占位符不绑定，多余参数忽略。 */
    static Map<String, Object> bind(String template, Object... args) {
        if (args == null || args.length == 0) {
            return Collections.emptyMap();
        }
        Map<String, Object> values = new LinkedHashMap<>();
        Matcher matcher = PLACEHOLDER.matcher(template);
        int index = 0;
        while (matcher.find() && index < args.length) {
            String name = matcher.group(1);
            if (!values.containsKey(name)) {
                values.put(name, args[index++]);
            }
        }
        return values;
    }

    /** 用绑定值替换占位符；未绑定的占位符原样保留。 */
    static String render(String template, Map<String, Object> values) {
        if (values.isEmpty()) {
            return template;
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            String replacement = values.containsKey(name) ? String.valueOf(values.get(name)) : matcher.group();
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
