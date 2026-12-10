package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.support.MutableClock;
import com.jayway.jsonpath.JsonPath;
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
    @DisplayName("API-397 重置期间其他 /api/ 请求返回 HTTP 503 + 50301，结束后恢复")
    void rejectsDuringReset() throws Exception {
        assertThat(gate.tryEnter()).isTrue();
        assertThat(gate.tryEnter()).as("同一时刻只允许一次重置").isFalse();

        MockHttpServletResponse rejected = new MockHttpServletResponse();
        assertThat(call("/api/v1/common/dicts", rejected).getRequest()).isNull();
        assertThat(rejected.getStatus()).isEqualTo(503);
        assertThat((Integer) JsonPath.read(rejected.getContentAsString(), "$.code"))
                .isEqualTo(50301);
        assertThat(call("/actuator/health", new MockHttpServletResponse()).getRequest())
                .as("非 /api/ 路径不受影响")
                .isNotNull();

        gate.exit();

        assertThat(call("/api/v1/common/dicts", new MockHttpServletResponse()).getRequest())
                .isNotNull();
    }
}
