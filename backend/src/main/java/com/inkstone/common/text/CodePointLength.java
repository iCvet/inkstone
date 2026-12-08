package com.inkstone.common.text;

import com.inkstone.common.error.FieldErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 字符串长度按 Unicode 码点计（NFR-017，api.md 1.9「首尾空白先去除再校验」），与 PRD「字数」一致；失败时字段级错误码为
 * {@code LENGTH}（api.md 1.4）。
 *
 * <p><b>去首尾空白的口径</b>：先按 {@link CodePoints#strip(String)} 去除首尾空白再计数——与 ECMAScript
 * {@code String.prototype.trim()} 相同，会去掉 U+0020、U+00A0、U+3000（全角空格）、U+FEFF、制表符与换行等（完整清单见
 * {@link CodePoints}）。前端 shared 的 {@code codePointLength(value, { trim: true })} 用 JS {@code trim()}，口径一致。
 *
 * <ul>
 *   <li>{@code null} 视为通过（必填用 {@code @NotNull} / {@code @NotBlank}）；
 *   <li>只含空白的字符串计为 0 个字：{@code min ≥ 1} 时得到 {@code LENGTH}（注意 {@code @NotBlank} 按
 *       {@link Character#isWhitespace(int)} 判断，不认 U+00A0、U+FEFF）；
 *   <li>本注解只校验、不修改值；保存时由 service 用 {@link CodePoints#strip(String)} 去除首尾空白，使保存内容与校验口径一致。
 * </ul>
 *
 * <p>{@code message} 缺省为通用文案「长度不符合要求」；分册给了字段文案的，在 DTO 上用 {@code message} 写分册文案。
 */
@Documented
@Constraint(validatedBy = CodePointLengthValidator.class)
@FieldErrorCode(FieldErrorItem.LENGTH)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface CodePointLength {

    /** 去首尾空白后的最少码点数（含）。 */
    int min() default 0;

    /** 去首尾空白后的最多码点数（含）。 */
    int max() default Integer.MAX_VALUE;

    String message() default FieldErrorItem.MESSAGE_LENGTH;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
