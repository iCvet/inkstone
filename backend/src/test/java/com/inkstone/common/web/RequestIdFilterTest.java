package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

    private static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
    private static final String NGINX_ID = "0123456789abcdef0123456789abcdef";

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource(
            nullValues = "null",
            value = {
                "/api/v1/buyer/orders, buyer",
                "/api/v1/merchant/orders/1, merchant",
                "/api/v1/ops, ops",
                "/api/v1/common/regions, common",
                "/api/v1/callbacks/alipay, callback",
                "/api/v1/test-support/reset, test-support",
                "/api/v1/unknown/x, null",
                "/actuator/health, null"
            })
    void resolvesClientFromPathPrefix(String path, String expected) {
        assertThat(RequestIdFilter.resolveClient(path)).isEqualTo(expected);
    }

    @Test
    @DisplayName("architecture.md 6.3 X-Request-Id 为 32 位小写十六进制时沿用为请求 ID（写入 MDC），请求结束后清除")
    void reusesNginxRequestId() throws Exception {
        assertThat(requestIdSeenByChain(NGINX_ID)).isEqualTo(NGINX_ID);
        assertThat(MDC.get(RequestContext.MDC_REQUEST_ID)).isNull();
    }

    @ParameterizedTest(name = "\"{0}\"")
    @NullAndEmptySource
    @ValueSource(
            strings = {
                "0123456789ABCDEF0123456789ABCDEF", // 大写
                "0123456789abcdef0123456789abcde", // 31 位
                "0123456789abcdef0123456789abcdef0", // 33 位
                "0123456789abcdef0123456789abcdeg", // 非十六进制
                "0123456789abcdef0123456789abcde\n", // 换行（日志注入）
                "0123456789abcdef 123456789abcdef", // 空格
                "c0a8012e-5f1b-4f7a-9c1e-2b7d1f0a9e33" // UUID 形态也不沿用
            })
    @DisplayName("architecture.md 6.3 X-Request-Id 缺失、大写、长度不符、含特殊字符时生成新的 UUID")
    void generatesUuidOtherwise(String header) throws Exception {
        String requestId = requestIdSeenByChain(header);

        assertThat(requestId).matches(UUID_PATTERN).isNotEqualTo(header);
    }

    private static String requestIdSeenByChain(String header) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/buyer/orders");
        if (header != null) {
            request.addHeader(RequestIdFilter.HEADER, header);
        }
        AtomicReference<String> seen = new AtomicReference<>();
        MockFilterChain chain = new MockFilterChain(new HttpServlet() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void service(HttpServletRequest req, HttpServletResponse resp) {
                seen.set(MDC.get(RequestContext.MDC_REQUEST_ID));
            }
        });
        new RequestIdFilter().doFilter(request, new MockHttpServletResponse(), chain);
        return seen.get();
    }
}
