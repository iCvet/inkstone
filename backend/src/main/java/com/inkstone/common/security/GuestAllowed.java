package com.inkstone.common.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 标在 controller 方法上：未登录或会话已过期时也可访问（api.md 1.2「游客可用」）。没有标注的接口默认需要登录。 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface GuestAllowed {}
