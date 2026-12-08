package com.inkstone.common.web;

import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.redis.RateLimiter;
import com.inkstone.common.redis.RedisKeys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * 通用 IP 限流（api.md 1.14）：全部 {@code /api/} 接口每 IP 每分钟 {@code inkstone.rate-limit.general.ip-per-minute} 次（缺省 600），
 * 超限返回 HTTP 429 + 42901（统一响应结构）。基于滑动窗口 {@link RateLimiter}（Redis 不可用时进程内计数，不因此拒绝服务）；客户端
 * IP 由 {@link ClientIpResolver} 解析。计数键 {@code ink:{env}:rl:general:{ip}}（API-406 按 {@code ink:test:rl:general:*} 删除）。
 * 在 {@link RequestIdFilter} 之后执行，42901 响应也带请求 ID。
 */
public class GeneralIpRateLimitFilter extends OncePerRequestFilter {

    /** 限流窗口。 */
    public static final Duration WINDOW = Duration.ofMinutes(1);

    private static final Logger log = LoggerFactory.getLogger(GeneralIpRateLimitFilter.class);
    private static final String API_PREFIX = "/api/";

    private final RateLimiter rateLimiter;
    private final RedisKeys keys;
    private final ClientIpResolver clientIpResolver;
    private final ApiResponses apiResponses;
    private final JsonMapper jsonMapper;
    private final int limitPerMinute;

    public GeneralIpRateLimitFilter(
            RateLimiter rateLimiter,
            RedisKeys keys,
            ClientIpResolver clientIpResolver,
            ApiResponses apiResponses,
            JsonMapper jsonMapper,
            int limitPerMinute) {
        if (limitPerMinute < 1) {
            throw new IllegalArgumentException("inkstone.rate-limit.general.ip-per-minute must be >= 1");
        }
        this.rateLimiter = rateLimiter;
        this.keys = keys;
        this.clientIpResolver = clientIpResolver;
        this.apiResponses = apiResponses;
        this.jsonMapper = jsonMapper;
        this.limitPerMinute = limitPerMinute;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI()
                .substring(request.getContextPath().length())
                .startsWith(API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String ip = clientIpResolver.resolve(request);
        if (rateLimiter.tryAcquire(keys.key("rl", "general", ip), limitPerMinute, WINDOW)) {
            chain.doFilter(request, response);
            return;
        }
        log.warn("general ip rate limit exceeded: ip={}, limit={}/min", ip, limitPerMinute);
        ErrorCode errorCode = ErrorCode.TOO_MANY_REQUESTS;
        response.setStatus(errorCode.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        jsonMapper.writeValue(
                response.getOutputStream(),
                apiResponses.failure(errorCode, errorCode.getMessageTemplate(), null, null));
    }
}
