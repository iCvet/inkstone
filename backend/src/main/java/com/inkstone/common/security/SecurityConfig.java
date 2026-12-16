package com.inkstone.common.security;

import com.inkstone.common.web.ApiResponses;
import com.inkstone.common.web.WebFilterConfig;
import java.util.Set;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

/**
 * 写操作 CSRF 过滤器的装配：在 {@link WebFilterConfig} 各过滤器之后、全部拦截器之前。目前只校验买家端，商家 / 运营端由 T-012 加入。
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(SecurityProperties.class)
public class SecurityConfig {

    static final int CSRF_ORDER = WebFilterConfig.TEST_DATA_RESET_GATE_ORDER + 10;

    @Bean
    public FilterRegistrationBean<CsrfFilter> csrfFilter(
            SecurityProperties properties, ApiResponses apiResponses, JsonMapper jsonMapper) {
        FilterRegistrationBean<CsrfFilter> registration = new FilterRegistrationBean<>(
                new CsrfFilter(Set.of("buyer"), properties.canonicalAllowedOrigins(), apiResponses, jsonMapper));
        registration.setOrder(CSRF_ORDER);
        return registration;
    }
}
