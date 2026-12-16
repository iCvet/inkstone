package com.inkstone.common.security;

import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.web.ApiResponses;
import com.inkstone.common.web.InterceptorOrders;
import com.inkstone.common.web.WebFilterConfig;
import java.util.List;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.ParameterCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.json.JsonMapper;

/**
 * 会话与 CSRF 的装配：写操作 CSRF 过滤器（{@link WebFilterConfig} 各过滤器之后、全部拦截器之前）与各端的会话拦截器。目前只有买家端，
 * 商家 / 运营端由 T-012 在此登记。
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfig {

    static final int CSRF_ORDER = WebFilterConfig.TEST_DATA_RESET_GATE_ORDER + 10;

    private static final String BUYER_PATHS = "/api/v1/buyer/**";

    @Bean
    public FilterRegistrationBean<CsrfFilter> csrfFilter(
            SecurityProperties properties, ApiResponses apiResponses, JsonMapper jsonMapper) {
        FilterRegistrationBean<CsrfFilter> registration = new FilterRegistrationBean<>(
                new CsrfFilter(Set.of("buyer"), properties.canonicalAllowedOrigins(), apiResponses, jsonMapper));
        registration.setOrder(CSRF_ORDER);
        return registration;
    }

    @Bean
    public WebMvcConfigurer sessionWebMvcConfigurer(SessionResolver sessionResolver) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(new GuestKeyInterceptor())
                        .addPathPatterns(BUYER_PATHS)
                        .order(InterceptorOrders.AUTH);
                registry.addInterceptor(new SessionAuthInterceptor(
                                OperatorType.BUYER, SecureCookie.BUYER_SESSION, sessionResolver))
                        .addPathPatterns(BUYER_PATHS)
                        .order(InterceptorOrders.AUTH);
            }

            @Override
            public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
                resolvers.add(new CurrentUserArgumentResolver());
            }
        };
    }

    /**
     * 接口文档中隐藏取自会话的身份参数。不用 {@code SpringDocUtils.addRequestWrapperToIgnore}：它只比较参数的外层类型，
     * {@code Optional<CurrentUser>} 仍会显示。
     */
    @Bean
    public ParameterCustomizer currentUserParameterHider() {
        CurrentUserArgumentResolver resolver = new CurrentUserArgumentResolver();
        return (documented, parameter) -> resolver.supportsParameter(parameter) ? null : documented;
    }

    /** 生成参数时已登记的 {@link CurrentUser} 结构一并去掉。 */
    @Bean
    public OpenApiCustomizer currentUserSchemaHider() {
        return openApi -> openApi.getComponents().getSchemas().remove(CurrentUser.class.getSimpleName());
    }
}
