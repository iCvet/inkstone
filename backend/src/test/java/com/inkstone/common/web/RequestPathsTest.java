package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

/** 按路径工作的过滤器共用的规范化路径段（coding-standards 7.1）。 */
class RequestPathsTest {

    private static MockHttpServletRequest request(String contextPath, String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", uri);
        request.setContextPath(contextPath);
        return request;
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/merchant/auth/login",
                "/api/v1/merchant;a=b/auth/login",
                "/api;x/v1/merchant/auth/login",
                "/api/v1/%6Derchant/auth/login",
                "//api//v1//merchant/auth/login/",
                "/api/v1/x/../merchant/auth/login",
                "/api/./v1/merchant/./auth/login"
            })
    @DisplayName("去路径参数、百分号解码、合并空段、处理 . 与 .. 后得到相同的路径段")
    void normalizesVariants(String uri) {
        assertThat(RequestPaths.segments(request("", uri)))
                .as(uri)
                .containsExactly("api", "v1", "merchant", "auth", "login");
    }

    @Test
    @DisplayName("在应用上下文内取路径段；根路径没有路径段；.. 不越过根")
    void contextPathAndEdges() {
        assertThat(RequestPaths.segments(request("/app", "/app/api/v1/ops/auth/me")))
                .containsExactly("api", "v1", "ops", "auth", "me");
        assertThat(RequestPaths.segments(request("", "/"))).isEmpty();
        assertThat(RequestPaths.segments(request("", "/../../api"))).containsExactly("api");
    }

    @Test
    @DisplayName("startsWith 逐段精确比较：相似前缀与大小写不同都不算")
    void startsWithComparesWholeSegments() {
        List<String> prefix = List.of("api", "v1", "ops");
        assertThat(RequestPaths.startsWith(request("", "/api/v1/ops/auth/login"), prefix))
                .isTrue();
        assertThat(RequestPaths.startsWith(request("", "/api/v1/ops"), prefix)).isTrue();
        assertThat(RequestPaths.startsWith(request("", "/api/v1/opsx/auth/login"), prefix))
                .isFalse();
        assertThat(RequestPaths.startsWith(request("", "/api/v1/Ops/auth/login"), prefix))
                .isFalse();
        assertThat(RequestPaths.startsWith(request("", "/api/v1"), prefix)).isFalse();
    }
}
