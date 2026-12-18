package com.inkstone.common.security;

import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.web.ApiResponses;
import com.inkstone.common.web.InterceptorOrders;
import com.inkstone.common.web.WebFilterConfig;
import java.util.List;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.ParameterCustomizer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import tools.jackson.databind.json.JsonMapper;

/**
 * 会话与 CSRF 的装配：写操作 CSRF 过滤器（{@link WebFilterConfig} 各过滤器之后、全部拦截器之前，覆盖买家 / 商家 / 运营三端）与各端的会话
 * 拦截器（三端分 Cookie、分路径前缀，REQ-002 规则 2）。买家端另有游客键拦截器；商家 / 运营端按空闲计时；商家端另有店铺拦截器
 * （{@link RequiresShop}）。
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfig {

    static final int CSRF_ORDER = WebFilterConfig.TEST_DATA_RESET_GATE_ORDER + 10;

    private static final String BUYER_PATHS = "/api/v1/buyer/**";
    private static final String MERCHANT_PATHS = "/api/v1/merchant/**";
    private static final String OPS_PATHS = "/api/v1/ops/**";

    /** 校验 {@code Origin} 的端（路径第三段，api.md 1.3「CSRF」）。 */
    static final Set<String> CSRF_CLIENTS = Set.of("buyer", "merchant", "ops");

    @Bean
    public FilterRegistrationBean<CsrfFilter> csrfFilter(
            SecurityProperties properties, ApiResponses apiResponses, JsonMapper jsonMapper) {
        FilterRegistrationBean<CsrfFilter> registration = new FilterRegistrationBean<>(
                new CsrfFilter(CSRF_CLIENTS, properties.canonicalAllowedOrigins(), apiResponses, jsonMapper));
        registration.setOrder(CSRF_ORDER);
        return registration;
    }

    /**
     * 商家端店铺拦截器（coding-standards 6-15）：认证之后、查询金额校验与参数解析之前。店铺端口按请求取用——没有店铺端口的切片测试中，
     * 只有标注了 {@link RequiresShop} 的接口才会用到它。
     */
    @Bean
    public WebMvcConfigurer merchantShopWebMvcConfigurer(ObjectProvider<MerchantShopResolver> shopResolver) {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(new MerchantShopInterceptor(
                                accountId -> shopResolver.getObject().findByMerchant(accountId)))
                        .addPathPatterns(MERCHANT_PATHS)
                        .order(InterceptorOrders.MERCHANT_SHOP);
            }

            @Override
            public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
                resolvers.add(new ShopAccessArgumentResolver());
            }
        };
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
                                OperatorType.BUYER, SecureCookie.BUYER_SESSION, sessionResolver, false))
                        .addPathPatterns(BUYER_PATHS)
                        .order(InterceptorOrders.AUTH);
                registry.addInterceptor(new SessionAuthInterceptor(
                                OperatorType.MERCHANT, SecureCookie.MERCHANT_SESSION, sessionResolver, true))
                        .addPathPatterns(MERCHANT_PATHS)
                        .order(InterceptorOrders.AUTH);
                registry.addInterceptor(new SessionAuthInterceptor(
                                OperatorType.OPS, SecureCookie.OPS_SESSION, sessionResolver, true))
                        .addPathPatterns(OPS_PATHS)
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
        ShopAccessArgumentResolver shopResolver = new ShopAccessArgumentResolver();
        return (documented, parameter) ->
                resolver.supportsParameter(parameter) || shopResolver.supportsParameter(parameter) ? null : documented;
    }

    /** 生成参数时已登记的 {@link CurrentUser}、{@link ShopAccess} 结构一并去掉。 */
    @Bean
    public OpenApiCustomizer currentUserSchemaHider() {
        return openApi -> {
            openApi.getComponents().getSchemas().remove(CurrentUser.class.getSimpleName());
            openApi.getComponents().getSchemas().remove(ShopAccess.class.getSimpleName());
        };
    }
}
