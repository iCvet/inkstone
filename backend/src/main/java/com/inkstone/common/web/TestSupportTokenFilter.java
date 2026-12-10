package com.inkstone.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 测试辅助接口的令牌校验（api/system.md 第 1 节、api.md 1.2，TL-B03；只在 test profile 注册）：{@code /api/v1/test-support/**} 的请求
 * 必须带有效 {@code X-Test-Support-Token}（判定见 {@link ClientIpResolver#hasValidTestSupportToken}），否则在路由匹配与参数解析之前
 * 直接返回 HTTP 404、无响应体——与路由不存在无法区分，也不会因方法不符等得到其他状态而暴露存在性。不记录请求参数。
 */
public class TestSupportTokenFilter extends OncePerRequestFilter {

    /** 测试辅助接口路径前缀。 */
    public static final String PATH_PREFIX = "/api/v1/test-support/";

    private static final Logger log = LoggerFactory.getLogger(TestSupportTokenFilter.class);

    private final ClientIpResolver clientIpResolver;

    public TestSupportTokenFilter(ClientIpResolver clientIpResolver) {
        this.clientIpResolver = clientIpResolver;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return !(path.startsWith(PATH_PREFIX) || path.equals(PATH_PREFIX.substring(0, PATH_PREFIX.length() - 1)));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (clientIpResolver.hasValidTestSupportToken(request)) {
            chain.doFilter(request, response);
            return;
        }
        log.warn(
                "test-support request rejected: missing or invalid token, {} {}",
                request.getMethod(),
                request.getRequestURI());
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        response.setContentLength(0);
    }
}
