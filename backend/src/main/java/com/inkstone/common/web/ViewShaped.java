package com.inkstone.common.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 按视图 / 场景取舍字段的响应结构（coding-standards 6-13）：
 *
 * <ul>
 *   <li>视图外字段：{@code @JsonInclude(NON_NULL)}，该视图中为 Java {@code null}，不输出；
 *   <li>视图内可空字段：{@code Optional<T>} + {@code @JsonInclude(NON_NULL)}，Java {@code null} 不输出、{@code Optional.empty()} 输出
 *       {@code null}；
 *   <li>其余字段不加 {@code NON_NULL}，为空时输出 {@code null}（api.md 1.4）。
 * </ul>
 *
 * <p>标注本注解的类<b>只经本类的静态工厂构造</b>（{@code of(OrderView view, …)}、{@code forBuyer(...)}、{@code withLogo(...)} 等），工厂参数
 * 用普通可空类型，由工厂决定 {@code null} / {@code Optional}。ArchUnit 约束：业务模块 dto 中带 {@code NON_NULL} 组件的类必须标注本注解；
 * 本注解类的构造器只能由本类及其嵌套类调用；{@code Optional} 字段只能出现在本注解类中且必须带 {@code NON_NULL}。
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ViewShaped {}
