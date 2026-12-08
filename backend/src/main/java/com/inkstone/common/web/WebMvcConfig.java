package com.inkstone.common.web;

import com.inkstone.common.redis.IdempotencyKeyArgumentResolver;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * MVC 横切配置：查询参数上的 {@code @MoneyInput} 金额校验（api.md 1.7），顺序在鉴权之后（{@link InterceptorOrders}）；
 * {@code IdempotencyKey} 参数解析（只作用于声明了该参数的接口，api.md 1.8）。
 */
@Configuration(proxyBeanMethods = false)
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new MoneyInputQueryInterceptor()).order(InterceptorOrders.MONEY_INPUT_QUERY);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new IdempotencyKeyArgumentResolver());
    }
}
