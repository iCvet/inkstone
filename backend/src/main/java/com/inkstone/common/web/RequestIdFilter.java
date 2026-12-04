package com.inkstone.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** 为每个请求生成请求 ID 并写入日志上下文；端按接口路径前缀判定（api.md 1.2）。 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    private static final String API_PREFIX = "/api/v1/";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        MDC.put(RequestContext.MDC_REQUEST_ID, UUID.randomUUID().toString());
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
