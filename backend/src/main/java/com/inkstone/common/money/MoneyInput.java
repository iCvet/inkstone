package com.inkstone.common.money;

import com.fasterxml.jackson.annotation.JacksonAnnotationsInside;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * 请求金额（api.md 1.7、coding-standards 6-8）。
 *
 * <ul>
 *   <li><b>请求体</b>：标在请求 DTO（{@code ..dto..} 中以 {@code Request} 结尾的类及其嵌套类）的 {@code BigDecimal} 字段上，只接受 JSON
 *       字符串且匹配 {@link MoneyInputs#PATTERN}；JSON 数字、科学计数法、负号、空串、超过 2 位小数都按该字段格式错误返回 40001
 *       （{@code code=INVALID}）。带本注解字段的类只能作 {@code @RequestBody} 参数。
 *   <li><b>查询参数</b>：只能写成 {@code @RequestParam("snake_case 名") @MoneyInput BigDecimal xxx}，由 common/web 的
 *       MoneyInputQueryInterceptor 按同一规则校验；<b>不支持</b> {@code @ModelAttribute} 查询对象中的金额字段，也不支持省略
 *       {@code @RequestParam}（以上写法由 ArchUnit 规则拦截）。
 * </ul>
 *
 * <p>只作用于标注的字段，不改变全局 BigDecimal 反序列化。范围另用 {@code @DecimalMin} / {@code @DecimalMax} 或分册专用码校验。
 */
@Documented
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@JacksonAnnotationsInside
@JsonDeserialize(using = MoneyInputDeserializer.class)
public @interface MoneyInput {}
