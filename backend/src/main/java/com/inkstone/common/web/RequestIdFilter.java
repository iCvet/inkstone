package com.inkstone.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 确定本次请求的请求 ID 并写入日志上下文；端按接口路径前缀判定（api.md 1.2）。
 *
 * <p>请求 ID 贯通（architecture.md 6.3）：demo / test 中 Nginx 以 {@code $request_id}（32 位小写十六进制）覆盖请求头
 * {@code X-Request-Id}，这里沿用它，使 Nginx 访问日志、应用日志与响应体 {@code request_id} 相同；请求头缺失或格式不符（dev
 * 直连、客户端自带任意值）时自行生成 UUID。只接受该格式，防止日志注入。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    /** Nginx 设置的请求 ID 请求头。 */
    public static final String HEADER = "X-Request-Id";

    private static final String API_PREFIX = "/api/v1/";
    private static final Pattern NGINX_REQUEST_ID = Pattern.compile("[0-9a-f]{32}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        MDC.put(RequestContext.MDC_REQUEST_ID, resolveRequestId(request.getHeader(HEADER)));
        String client = resolveClient(
                request.getRequestURI().substring(request.getContextPath().length()));
        if (client != null) {
            MDC.put(RequestContext.MDC_CLIENT, client);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.clear();
        }
    }

    static String resolveRequestId(String header) {
        if (header != null && NGINX_REQUEST_ID.matcher(header).matches()) {
            return header;
        }
        return UUID.randomUUID().toString();
    }

    static String resolveClient(String path) {
        if (!path.startsWith(API_PREFIX)) {
            return null;
        }
        String rest = path.substring(API_PREFIX.length());
        int slash = rest.indexOf('/');
        String segment = slash < 0 ? rest : rest.substring(0, slash);
        return switch (segment) {
            case "buyer", "merchant", "ops", "common", "test-support" -> segment;
            case "callbacks" -> "callback";
            default -> null;
        };
    }
}
