package com.inkstone.common.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标在商家端 controller 类或方法上：该接口需要店铺（coding-standards 6-15，api.md 1.9 第 1 步）。{@link MerchantShopInterceptor} 在认证之后、
 * 请求体与参数解析之前判定：没有店铺（入驻申请人）→ 40302；{@link #writable()} 为 {@code true} 且店铺已冻结 → 40303。处理方法以参数
 * {@link ShopAccess} 接收当前店铺。方法上的注解覆盖类上的注解。
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresShop {

    /** 写接口（冻结受限）：店铺已冻结时 40303。读接口为 {@code false}，冻结店铺照常可查。 */
    boolean writable() default false;
}
