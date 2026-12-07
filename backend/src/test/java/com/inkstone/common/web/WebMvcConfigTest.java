package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.handler.MappedInterceptor;

/** 拦截器顺序（coding-standards 6-8）：查询金额校验按常量排在鉴权之后，与注册先后无关。 */
class WebMvcConfigTest {

    /** 暴露排序后的拦截器列表。 */
    static class ExposedRegistry extends InterceptorRegistry {
        List<Object> sorted() {
            return getInterceptors();
        }
    }

    @Test
    @DisplayName("先注册金额拦截器、后注册鉴权拦截器，执行顺序仍是鉴权在前")
    void moneyInterceptorRunsAfterAuth() {
        ExposedRegistry registry = new ExposedRegistry();
        new WebMvcConfig().addInterceptors(registry);
        HandlerInterceptor auth = new HandlerInterceptor() {};
        registry.addInterceptor(auth).order(InterceptorOrders.AUTH);

        List<Object> sorted = registry.sorted();

        assertThat(sorted).hasSize(2);
        assertThat(unwrap(sorted.get(0))).isSameAs(auth);
        assertThat(unwrap(sorted.get(1))).isInstanceOf(MoneyInputQueryInterceptor.class);
        assertThat(InterceptorOrders.AUTH).isLessThan(InterceptorOrders.MONEY_INPUT_QUERY);
    }

    private static Object unwrap(Object interceptor) {
        return interceptor instanceof MappedInterceptor mapped ? mapped.getInterceptor() : interceptor;
    }
}
