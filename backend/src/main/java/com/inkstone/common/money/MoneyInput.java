package com.inkstone.common.money;

import com.fasterxml.jackson.annotation.JacksonAnnotationsInside;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * 请求金额（api.md 1.7、coding-standards 6-8）：标在请求 DTO 的 {@code BigDecimal} 字段或查询参数上。
 *
 * <p>请求体中只接受 JSON 字符串且匹配 {@link MoneyInputs#PATTERN}；JSON 数字、科学计数法、负号、空串、超过 2 位小数都按
 * 该字段格式错误返回 40001（{@code code=INVALID}）。{@code @RequestParam} 查询参数由 common/web 的 MoneyInputQueryInterceptor 按同一规则校验。只作用于标注的字段，
 * 不改变全局 BigDecimal 反序列化。范围另用 {@code @DecimalMin} / {@code @DecimalMax} 或分册专用码校验。
 */
@Documented
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@JacksonAnnotationsInside
@JsonDeserialize(using = MoneyInputDeserializer.class)
public @interface MoneyInput {}
