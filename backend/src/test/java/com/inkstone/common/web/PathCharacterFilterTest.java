package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.support.MutableClock;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

class PathCharacterFilterTest {

    private final PathCharacterFilter filter = new PathCharacterFilter(
            new ApiResponses(MutableClock.at("2026-11-21T14:35:12")),
            JsonMapper.builder().build());

    private MockFilterChain call(String uri, String query, MockHttpServletResponse response) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setQueryString(query);
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, response, chain);
        return chain;
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/test-support;a=b/reset",
                "/api/v1;x/test-support/reset",
                "/api/v1/%74est-support/reset",
                "/api/v1/test%2Dsupport/reset",
                "/api/v1/common/dicts;jsessionid=1",
                "/files/pub/%2e%2e/private/a.png"
            })
    @DisplayName("api.md 2.2 请求路径含 ; 或 %：HTTP 404 + 40401 统一响应，不进入后续处理")
    void rejectsSemicolonAndPercent(String uri) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThat(call(uri, null, response).getRequest()).isNull();
        assertThat(response.getStatus()).isEqualTo(404);
        assertThat((Integer) JsonPath.read(response.getContentAsString(), "$.code"))
                .isEqualTo(40401);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/common/dicts", "/api/v1/test-support/reset", "/actuator/health"})
    @DisplayName("api.md 2.2 只看路径、不看查询串：普通路径与查询串中的 ; / % 放行")
    void passesOtherRequests(String uri) throws Exception {
        assertThat(call(uri, "types=A%2CB;x", new MockHttpServletResponse()).getRequest())
                .isNotNull();
    }
}
