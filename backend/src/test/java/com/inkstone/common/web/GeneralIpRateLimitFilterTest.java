package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.redis.LocalRateLimiter;
import com.inkstone.common.redis.RedisKeys;
import com.inkstone.support.MutableClock;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

class GeneralIpRateLimitFilterTest {

    private final AtomicInteger limit = new AtomicInteger(2);
    private final GeneralIpRateLimitFilter filter = new GeneralIpRateLimitFilter(
            new LocalRateLimiter(1),
            new RedisKeys("test"),
            new ClientIpResolver(false, null),
            new ApiResponses(MutableClock.at("2026-11-21T14:35:12")),
            JsonMapper.builder().build(),
            limit::get);

    private MockHttpServletResponse call(String uri) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setRemoteAddr("203.0.113.5");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    @DisplayName("api.md 1.14 超限返回 HTTP 429 + 42901 统一响应；门限每次请求读取，可在运行时调整（API-406，CR-T-006 建议 8）")
    void limitsAndReadsThresholdPerRequest() throws Exception {
        assertThat(call("/api/v1/common/x").getStatus()).isEqualTo(200);
        assertThat(call("/api/v1/common/x").getStatus()).isEqualTo(200);
        MockHttpServletResponse rejected = call("/api/v1/common/x");
        assertThat(rejected.getStatus()).isEqualTo(429);
        assertThat(rejected.getContentAsString()).contains("\"code\":42901");

        limit.set(3);
        assertThat(call("/api/v1/common/x").getStatus()).isEqualTo(200);
        assertThat(call("/api/v1/common/x").getStatus()).isEqualTo(429);
    }

    @Test
    @DisplayName("非 /api/ 路径不计数")
    void ignoresNonApiPaths() throws Exception {
        limit.set(1);
        for (int i = 0; i < 3; i++) {
            assertThat(call("/actuator/health").getStatus()).isEqualTo(200);
        }
    }
}
