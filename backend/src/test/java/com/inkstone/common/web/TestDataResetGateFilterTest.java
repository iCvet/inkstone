package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.support.MutableClock;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.FilterChain;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

class TestDataResetGateFilterTest {

    private final TestDataResetGate gate = new TestDataResetGate();
    private final TestDataResetGateFilter filter = new TestDataResetGateFilter(
            gate,
            new ApiResponses(MutableClock.at("2026-11-21T14:35:12")),
            JsonMapper.builder()
                    .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                    .build());

    private MockFilterChain call(String uri, MockHttpServletResponse response) throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(new MockHttpServletRequest("GET", uri), response, chain);
        return chain;
    }

    @Test
    @DisplayName("API-397 重置期间其他 /api/ 请求（含测试辅助路径及其变体）返回 HTTP 503 + 50301，结束后恢复")
    void rejectsDuringReset() throws Exception {
        assertThat(gate.tryEnter()).isTrue();
        assertThat(gate.tryEnter()).as("同一时刻只允许一次重置").isFalse();

        for (String uri :
                new String[] {"/api/v1/common/dicts", "/api;x/v1/common/dicts", "/api/v1/test-support/reset"}) {
            MockHttpServletResponse rejected = new MockHttpServletResponse();
            assertThat(call(uri, rejected).getRequest()).as(uri).isNull();
            assertThat(rejected.getStatus()).isEqualTo(503);
            assertThat((Integer) JsonPath.read(rejected.getContentAsString(), "$.code"))
                    .isEqualTo(50301);
        }
        assertThat(call("/actuator/health", new MockHttpServletResponse()).getRequest())
                .as("非 /api/ 路径不受影响")
                .isNotNull();

        gate.exit();

        assertThat(call("/api/v1/common/dicts", new MockHttpServletResponse()).getRequest())
                .isNotNull();
    }

    @Test
    @DisplayName("API-397 第 1 步 (b) 业务请求处理期间计入在途、结束即释放；测试辅助请求与非 /api/ 请求不计入")
    void countsInFlightBusinessRequests() throws Exception {
        AtomicInteger seen = new AtomicInteger(-1);
        FilterChain observing = (request, response) -> seen.set(gate.inFlight());

        filter.doFilter(
                new MockHttpServletRequest("GET", "/api/v1/common/dicts"), new MockHttpServletResponse(), observing);
        assertThat(seen).hasValue(1);
        filter.doFilter(
                new MockHttpServletRequest("POST", "/api/v1/test-support/reset"),
                new MockHttpServletResponse(),
                observing);
        assertThat(seen).hasValue(0);
        filter.doFilter(
                new MockHttpServletRequest("GET", "/actuator/health"), new MockHttpServletResponse(), observing);
        assertThat(seen).hasValue(0);
        assertThat(gate.inFlight()).isZero();
    }

    @Test
    @DisplayName("处理抛出异常时同样释放在途计数")
    void releasesOnException() {
        FilterChain failing = (request, response) -> {
            throw new IllegalStateException("boom");
        };

        try {
            filter.doFilter(
                    new MockHttpServletRequest("GET", "/api/v1/common/dicts"), new MockHttpServletResponse(), failing);
        } catch (Exception expected) {
            // 由上层异常处理
        }

        assertThat(gate.inFlight()).isZero();
    }

    @Test
    @DisplayName("awaitIdle：在途归零即返回 true，超时返回 false")
    void awaitIdle() throws Exception {
        assertThat(gate.awaitIdle(Duration.ofMillis(10))).isTrue();
        gate.tryAcquire();
        assertThat(gate.awaitIdle(Duration.ofMillis(50))).isFalse();
        new Thread(() -> {
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    gate.release();
                })
                .start();
        assertThat(gate.awaitIdle(Duration.ofSeconds(5))).isTrue();
    }
}
