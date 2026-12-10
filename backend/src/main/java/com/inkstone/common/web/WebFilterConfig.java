package com.inkstone.common.web;

import com.inkstone.common.redis.RateLimiter;
import com.inkstone.common.redis.RedisKeys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import tools.jackson.databind.json.JsonMapper;

/**
 * 依赖 Redis 能力的 servlet 过滤器、客户端 IP 解析器与测试辅助过滤器。过滤器顺序：{@link RequestIdFilter}（最先）→ 拒绝含 {@code ;} / {@code %} 的路径 → 通用 IP 限流 →
 * 测试辅助令牌（仅 test）→ 测试数据重置闸门（仅 test）→ 其他。
 *
 * <p>技术配置：{@code inkstone.rate-limit.general.ip-per-minute}（api.md 1.14，缺省 600）；
 * {@code inkstone.test-support.token}（← {@code INKSTONE_TEST_SUPPORT_TOKEN}，只在 test profile 使用）。
 */
@Configuration(proxyBeanMethods = false)
public class WebFilterConfig {

    /** 通用 IP 限流过滤器的顺序：紧随 {@link RequestIdFilter}。 */
    public static final int GENERAL_IP_RATE_LIMIT_ORDER = Ordered.HIGHEST_PRECEDENCE + 10;

    /** 拒绝含 {@code ;} / {@code %} 的请求路径（api.md 2.2）：紧接 {@link RequestIdFilter} 之后、其他过滤器之前。 */
    public static final int PATH_CHARACTER_ORDER = Ordered.HIGHEST_PRECEDENCE + 1;

    /** 测试辅助令牌校验（仅 test profile）：在通用 IP 限流之后（令牌无效的请求照常计数，api.md 1.14）。 */
    public static final int TEST_SUPPORT_TOKEN_ORDER = GENERAL_IP_RATE_LIMIT_ORDER + 10;

    /** 测试数据重置闸门（仅 test profile）：令牌无效的测试辅助请求先得到 404，不暴露重置状态。 */
    public static final int TEST_DATA_RESET_GATE_ORDER = TEST_SUPPORT_TOKEN_ORDER + 10;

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

    @Bean
    public FilterRegistrationBean<PathCharacterFilter> pathCharacterFilter(
            ApiResponses apiResponses, JsonMapper jsonMapper) {
        FilterRegistrationBean<PathCharacterFilter> registration =
                new FilterRegistrationBean<>(new PathCharacterFilter(apiResponses, jsonMapper));
        registration.setOrder(PATH_CHARACTER_ORDER);
        return registration;
    }

    @Bean
    @Profile("test")
    public FilterRegistrationBean<TestSupportTokenFilter> testSupportTokenFilter(ClientIpResolver clientIpResolver) {
        FilterRegistrationBean<TestSupportTokenFilter> registration =
                new FilterRegistrationBean<>(new TestSupportTokenFilter(clientIpResolver));
        registration.setOrder(TEST_SUPPORT_TOKEN_ORDER);
        return registration;
    }

    @Bean
    @Profile("test")
    public TestDataResetGate testDataResetGate() {
        return new TestDataResetGate();
    }

    @Bean
    @Profile("test")
    public FilterRegistrationBean<TestDataResetGateFilter> testDataResetGateFilter(
            TestDataResetGate testDataResetGate, ApiResponses apiResponses, JsonMapper jsonMapper) {
        FilterRegistrationBean<TestDataResetGateFilter> registration =
                new FilterRegistrationBean<>(new TestDataResetGateFilter(testDataResetGate, apiResponses, jsonMapper));
        registration.setOrder(TEST_DATA_RESET_GATE_ORDER);
        return registration;
    }
}
