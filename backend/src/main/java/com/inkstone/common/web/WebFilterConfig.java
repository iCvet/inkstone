package com.inkstone.common.web;

import com.inkstone.common.redis.RateLimiter;
import com.inkstone.common.redis.RedisKeys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import tools.jackson.databind.json.JsonMapper;

/**
 * 依赖 Redis 能力的 servlet 过滤器与客户端 IP 解析器。过滤器顺序：{@link RequestIdFilter}（最先）→ 通用 IP 限流 → 其他。
 *
 * <p>技术配置：{@code inkstone.rate-limit.general.ip-per-minute}（api.md 1.14，缺省 600）；
 * {@code inkstone.test-support.token}（← {@code INKSTONE_TEST_SUPPORT_TOKEN}，只在 test profile 使用）。
 */
@Configuration(proxyBeanMethods = false)
public class WebFilterConfig {

    /** 通用 IP 限流过滤器的顺序：紧随 {@link RequestIdFilter}。 */
    public static final int GENERAL_IP_RATE_LIMIT_ORDER = Ordered.HIGHEST_PRECEDENCE + 10;

    @Bean
    public ClientIpResolver clientIpResolver(
            Environment environment, @Value("${inkstone.test-support.token:}") String testSupportToken) {
        return new ClientIpResolver(environment.acceptsProfiles(Profiles.of("test")), testSupportToken);
    }

    @Bean
    public FilterRegistrationBean<GeneralIpRateLimitFilter> generalIpRateLimitFilter(
            RateLimiter rateLimiter,
            RedisKeys redisKeys,
            ClientIpResolver clientIpResolver,
            ApiResponses apiResponses,
            JsonMapper jsonMapper,
            @Value("${inkstone.rate-limit.general.ip-per-minute:600}") int limitPerMinute) {
        if (limitPerMinute < 1) {
            throw new IllegalArgumentException("inkstone.rate-limit.general.ip-per-minute must be >= 1");
        }
        FilterRegistrationBean<GeneralIpRateLimitFilter> registration =
                new FilterRegistrationBean<>(new GeneralIpRateLimitFilter(
                        rateLimiter, redisKeys, clientIpResolver, apiResponses, jsonMapper, () -> limitPerMinute));
        registration.setOrder(GENERAL_IP_RATE_LIMIT_ORDER);
        return registration;
    }
}
