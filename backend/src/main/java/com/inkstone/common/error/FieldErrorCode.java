package com.inkstone.common.error;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标在自定义 Bean Validation 约束注解上，声明该约束失败时的字段级错误码（api.md 1.4「字段级错误码」）：
 * 分册专用码（如 {@code PHONE_FORMAT}、{@code PATTERN}）或通用码（如码点长度注解声明 {@code LENGTH}）。
 * 专用码必须在分册参数表的「校验规则」列登记。
 */
@Documented
@Target(ElementType.ANNOTATION_TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface FieldErrorCode {

    String value();
}
