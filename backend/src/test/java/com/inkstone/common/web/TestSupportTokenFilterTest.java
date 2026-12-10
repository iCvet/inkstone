package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class TestSupportTokenFilterTest {

    private static final String TOKEN = "it-token";

    private final TestSupportTokenFilter filter = new TestSupportTokenFilter(new ClientIpResolver(true, TOKEN));

    private MockHttpServletResponse call(String method, String uri, String token) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        if (token != null) {
            request.addHeader(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, token);
        }
        request.setContent("{\"dataset\":\"BASE\"}".getBytes());
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        if (chain.getRequest() != null) {
            response.setStatus(299);
        }
        return response;
    }

    @Test
    @DisplayName("api/system.md 第 1 节 令牌缺失或不符：HTTP 404、无响应体，不进入后续处理（方法不符也一样）")
    void rejectsMissingOrWrongToken() throws Exception {
        for (MockHttpServletResponse response : new MockHttpServletResponse[] {
            call("POST", "/api/v1/test-support/reset", null),
            call("POST", "/api/v1/test-support/reset", "wrong"),
            call("GET", "/api/v1/test-support/reset", "it-token "),
            call("PUT", "/api/v1/test-support/params/P-01", ""),
            call("GET", "/api/v1/test-support", null)
        }) {
            assertThat(response.getStatus()).isEqualTo(404);
            assertThat(response.getContentAsByteArray()).isEmpty();
        }
    }

    @Test
    @DisplayName("有效令牌放行；其他路径不校验令牌")
    void passesValidTokenAndOtherPaths() throws Exception {
        assertThat(call("POST", "/api/v1/test-support/reset", TOKEN).getStatus())
                .isEqualTo(299);
        assertThat(call("GET", "/api/v1/common/dicts", null).getStatus()).isEqualTo(299);
        assertThat(call("GET", "/api/v1/test-supportx", null).getStatus()).isEqualTo(299);
    }

    @Test
    @DisplayName("api/system.md 第 1 节 未配置令牌或非 test profile 时一律无效（同一判定）")
    void noTokenConfiguredRejectsAll() throws Exception {
        TestSupportTokenFilter unconfigured = new TestSupportTokenFilter(new ClientIpResolver(true, ""));
        TestSupportTokenFilter nonTest = new TestSupportTokenFilter(new ClientIpResolver(false, TOKEN));
        for (TestSupportTokenFilter candidate : new TestSupportTokenFilter[] {unconfigured, nonTest}) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/test-support/reset");
            request.addHeader(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN);
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            candidate.doFilter(request, response, chain);

            assertThat(chain.getRequest()).isNull();
            assertThat(response.getStatus()).isEqualTo(404);
        }
    }
}
