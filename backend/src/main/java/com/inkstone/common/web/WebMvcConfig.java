package com.inkstone.common.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** MVC 横切配置：查询参数上的 {@code @MoneyInput} 金额校验（api.md 1.7），顺序在鉴权之后（{@link InterceptorOrders}）。 */
@Configuration(proxyBeanMethods = false)
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new MoneyInputQueryInterceptor()).order(InterceptorOrders.MONEY_INPUT_QUERY);
    }
}
