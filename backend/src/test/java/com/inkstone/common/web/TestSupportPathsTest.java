package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

/** 测试辅助路径的唯一判定（api/system.md 第 1 节），路径段规范化见 {@link RequestPathsTest}。 */
class TestSupportPathsTest {

    private static MockHttpServletRequest request(String contextPath, String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", uri);
        request.setContextPath(contextPath);
        return request;
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/test-support/reset",
                "/api/v1/test-support",
                "/api/v1/test-support/",
                "/api/v1/test-support;a=b/reset",
                "/api/v1;x/test-support/reset",
                "/api;x=1/v1/test-support/params/P-02",
                "/api/v1/%74est-support/reset",
                "/api/v1/test%2Dsupport/reset",
                "/api/v1/test%2dsupport/reset",
                "//api//v1//test-support/reset",
                "/api/v1/x/../test-support/reset",
                "/api/./v1/test-support/reset"
            })
    @DisplayName("api/system.md 第 1 节 去路径参数、百分号解码后前三段为 api / v1 / test-support 即为测试辅助路径")
    void matchesNormalizedTestSupportPaths(String uri) {
        assertThat(TestSupportPaths.matches(request("", uri))).as(uri).isTrue();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/test-supportx/reset",
                "/api/v1/test-suppor/reset",
                "/api/v1/common/dicts",
                "/api/v2/test-support/reset",
                "/v1/test-support/reset",
                "/api/v1/Test-Support/reset",
                "/actuator/health",
                "/"
            })
    @DisplayName("其他路径（含相似前缀、大小写不同、版本不同）不是测试辅助路径")
    void doesNotMatchOtherPaths(String uri) {
        assertThat(TestSupportPaths.matches(request("", uri))).as(uri).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/app/api/v1/test-support/reset", "/app/api/v1;x/test-support/reset"})
    @DisplayName("在应用上下文内判定")
    void judgesWithinContextPath(String uri) {
        assertThat(TestSupportPaths.matches(request("/app", uri))).isTrue();
    }
}
