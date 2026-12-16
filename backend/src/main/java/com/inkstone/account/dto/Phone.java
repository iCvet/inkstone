package com.inkstone.account.dto;

import com.inkstone.common.error.FieldErrorCode;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 登录手机号：1 开头的 11 位数字，失败时字段级错误码 {@code PHONE_FORMAT}（api/account.md）；{@code null} 视为通过。 */
@Documented
@Constraint(validatedBy = {})
@Pattern(regexp = "1\\d{10}")
@ReportAsSingleViolation
@FieldErrorCode("PHONE_FORMAT")
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Phone {

    String message() default "请输入正确的手机号";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
