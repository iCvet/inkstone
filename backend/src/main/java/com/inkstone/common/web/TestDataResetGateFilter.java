package com.inkstone.common.web;

import com.inkstone.common.error.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * 测试数据重置期间拒绝其他请求（API-397，tasks.md T-009 DoD；只在 test profile 注册）：{@link TestDataResetGate} 标记重置进行中时，
 * {@code /api/} 下的请求返回 HTTP 503 + 50301（统一响应结构）；未在重置时，非测试辅助请求计入在途计数（重置第 1 步等待其归零）。
 * 路径按 {@link TestSupportPaths} 的规范化路径段判定。重置请求本身在标记之前已通过本过滤器。
 */
public class TestDataResetGateFilter extends OncePerRequestFilter {

    private final TestDataResetGate gate;
    private final ApiResponses apiResponses;
    private final JsonMapper jsonMapper;

    public TestDataResetGateFilter(TestDataResetGate gate, ApiResponses apiResponses, JsonMapper jsonMapper) {
        this.gate = gate;
        this.apiResponses = apiResponses;
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        List<String> segments = TestSupportPaths.segments(request);
        return segments.isEmpty() || !"api".equals(segments.get(0));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (TestSupportPaths.matches(request)) {
            // 测试辅助请求（含重置本身）不计入在途：重置请求要等待的正是其他请求
            if (!gate.isResetting()) {
                chain.doFilter(request, response);
                return;
            }
        } else if (gate.tryAcquire()) {
            try {
                chain.doFilter(request, response);
            } finally {
                gate.release();
            }
            return;
        }
        ErrorCode errorCode = ErrorCode.SERVICE_UNAVAILABLE;
        response.setStatus(errorCode.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        jsonMapper.writeValue(
                response.getOutputStream(),
                apiResponses.failure(errorCode, errorCode.getMessageTemplate(), null, null));
    }
}
