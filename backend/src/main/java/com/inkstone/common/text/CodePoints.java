package com.inkstone.common.text;

/**
 * 按 Unicode 码点计长与去首尾空白（NFR-017、api.md 1.9）。扩展区汉字（如 𠮷）在 UTF-16 中占 2 个 {@code char}，按码点计 1 个字。
 *
 * <p><b>去首尾空白的口径</b>（CR-T-005 建议 8）：与 ECMAScript {@code String.prototype.trim()} 相同，即前端 shared
 * {@code codePointLength(value, { trim: true })} 的口径，前后端计数一致。去除的字符：
 *
 * <ul>
 *   <li>Unicode 空格分隔符（Zs 类，含 U+0020 空格、U+00A0 不换行空格、U+3000 全角空格、U+2000～U+200A 等）；
 *   <li>U+0009 制表符、U+000B、U+000C、U+FEFF（BOM / 零宽不换行空格）；
 *   <li>行终止符 U+000A、U+000D、U+2028、U+2029。
 * </ul>
 *
 * <p>不用 Java {@link String#trim()}（只去 ≤ U+0020）和 {@link String#strip()}（不去 U+00A0、U+FEFF），二者都与前端不一致。
 * 零宽空格 U+200B 等格式字符（Cf 类，U+FEFF 除外）不属于空白，不去除。
 */
public final class CodePoints {

    private CodePoints() {}

    /** 码点数；{@code null} 为 0。不去空白。 */
    public static int length(CharSequence value) {
        return value == null ? 0 : Character.codePointCount(value, 0, value.length());
    }

    /** 去首尾空白（口径见类说明）；{@code null} 返回 {@code null}。 */
    public static String strip(String value) {
        if (value == null) {
            return null;
        }
        int start = 0;
        int end = value.length();
        while (start < end && isBlank(value.charAt(start))) {
            start++;
        }
        while (end > start && isBlank(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(start, end);
    }

    /** 去首尾空白后的码点数；{@code null} 为 0。 */
    public static int strippedLength(String value) {
        return length(strip(value));
    }

    /**
     * 是否为 ECMAScript WhiteSpace 或 LineTerminator。这些字符都在基本多文种平面（BMP）内，按 {@code char} 判断即可，
     * 不会截断代理对。
     */
    static boolean isBlank(char c) {
        return switch (c) {
            case '\t', '\n', '\u000B', '\f', '\r', '\u2028', '\u2029', '\uFEFF' -> true;
            default -> Character.getType(c) == Character.SPACE_SEPARATOR;
        };
    }
}
