package com.inkstone.common.error;

/**
 * 字段级错误（api.md 1.4「字段级错误码」，coding-standards 4.1.1）：只出现在 40001 响应的 {@code errors} 中。
 *
 * @param field 请求中的字段名（snake_case；嵌套用 JSON 路径，如 {@code items[0].sku_id}）或请求头名
 * @param code 字段错误码：{@link #REQUIRED} / {@link #LENGTH} / {@link #INVALID_ENUM} / {@link #INVALID} 或分册专用码
 * @param message 字段的中文提示，前端只回显它
 */
public record FieldErrorItem(String field, String code, String message) {

    /** 缺失或为空。 */
    public static final String REQUIRED = "REQUIRED";

    /** 长度（码点）不在范围内。 */
    public static final String LENGTH = "LENGTH";

    /** 枚举值不在白名单。 */
    public static final String INVALID_ENUM = "INVALID_ENUM";

    /** 缺省：格式或取值不正确。 */
    public static final String INVALID = "INVALID";

    /** 分册未给出文案时的通用提示（api.md 1.4）。 */
    public static final String MESSAGE_REQUIRED = "不能为空";

    public static final String MESSAGE_LENGTH = "长度不符合要求";
    public static final String MESSAGE_INVALID = "格式不正确";

    /** 字段错误码对应的通用提示；分册专用码没有通用提示，退回「格式不正确」。 */
    public static String defaultMessage(String code) {
        return switch (code) {
            case REQUIRED -> MESSAGE_REQUIRED;
            case LENGTH -> MESSAGE_LENGTH;
            default -> MESSAGE_INVALID;
        };
    }
}
