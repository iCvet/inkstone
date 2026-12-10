package com.inkstone.common.web;

import com.inkstone.common.error.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * 拒绝请求路径含 {@code ;}（路径参数）或 {@code %}（百分号编码）的请求（api.md 2.2，全部 profile）：按不存在的接口返回 HTTP 404 +
 * 40401（统一响应结构），记 WARN。只看请求路径、不看查询串。这两种写法会使原始路径与路由匹配用的规范化路径不一致，令按路径工作的过滤器
 * 被绕过；本项目的接口路径段只由 ASCII 字母、数字与 {@code - _ .} 组成，合法客户端不会产生。紧接 {@link RequestIdFilter} 之后执行。
 */
public class PathCharacterFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(PathCharacterFilter.class);

    private final ApiResponses apiResponses;
    private final JsonMapper jsonMapper;

    public PathCharacterFilter(ApiResponses apiResponses, JsonMapper jsonMapper) {
        this.apiResponses = apiResponses;
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (uri.indexOf(';') < 0 && uri.indexOf('%') < 0) {
            chain.doFilter(request, response);
            return;
        }
        log.warn("request rejected: path contains ';' or '%', {} {}", request.getMethod(), uri);
        ErrorCode errorCode = ErrorCode.NOT_FOUND;
        response.setStatus(errorCode.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        jsonMapper.writeValue(
                response.getOutputStream(),
                apiResponses.failure(errorCode, errorCode.getMessageTemplate(), null, null));
    }
}
