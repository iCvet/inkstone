package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.support.MutableClock;
import com.jayway.jsonpath.JsonPath;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = ApiResponseWebMvcTest.SampleController.class)
@Import({ApiResponses.class, ApiResponseWebMvcTest.ClockTestConfig.class, ApiResponseWebMvcTest.SampleController.class})
class ApiResponseWebMvcTest {

    private static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("api.md 1.4 成功响应统一包装：snake_case、null 不省略、无 errors、带请求 ID 与服务器时间")
    void wrapsSuccessfulBody() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/ok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("ok"))
                .andExpect(jsonPath("$.data.order_no").value("2026112114350101"))
                .andExpect(jsonPath("$.data.buyer_remark").isEmpty())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.request_id").value(matchesPattern(UUID_PATTERN)))
                .andExpect(jsonPath("$.server_time").value("2026-11-21T14:35:12+08:00"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("\"buyer_remark\":null");
    }

    @Test
    @DisplayName("architecture.md 6.3 沿用 Nginx 的 X-Request-Id：响应 request_id 与处理请求时日志上下文（MDC）中的相同")
    void responseRequestIdEqualsNginxIdAndMdc() throws Exception {
        String nginxId = "0123456789abcdef0123456789abcdef";

        mockMvc.perform(get("/test/mdc").header(RequestIdFilter.HEADER, nginxId))
                .andExpect(jsonPath("$.request_id").value(nginxId))
                .andExpect(jsonPath("$.data.request_id").value(nginxId));
    }

    @Test
    @DisplayName("architecture.md 6.3 X-Request-Id 格式不符时响应 request_id 为新生成的 UUID，且与 MDC 中的相同")
    void responseRequestIdIsGeneratedForInvalidHeader() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/mdc").header(RequestIdFilter.HEADER, "forged\nline"))
                .andExpect(jsonPath("$.request_id").value(matchesPattern(UUID_PATTERN)))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        String requestId = JsonPath.read(body, "$.request_id");
        assertThat((String) JsonPath.read(body, "$.data.request_id")).isEqualTo(requestId);
    }

    @Test
    @DisplayName("api.md 1.6 时刻输出为北京时间 +08:00、精确到秒")
    void writesOffsetDateTimeInBeijingTimeToSeconds() throws Exception {
        mockMvc.perform(get("/test/ok")).andExpect(jsonPath("$.data.paid_at").value("2026-11-21T14:35:12+08:00"));
    }

    @Test
    @DisplayName("业务异常返回错误码、统一文案与对应 HTTP 状态")
    void mapsBizException() throws Exception {
        mockMvc.perform(get("/test/biz"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40901))
                .andExpect(jsonPath("$.message").value("数据已变化，请刷新后重试"))
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.request_id").value(matchesPattern(UUID_PATTERN)));
    }

    @Test
    @DisplayName("Bean Validation 失败返回 40001 与字段级 errors（字段名 snake_case）")
    void mapsBeanValidationToFieldErrors() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buyer_remark\":\"  \",\"nick_name\":\"砚友𠮷1234\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.message").value("参数校验失败"))
                .andExpect(jsonPath("$.errors", hasSize(2)))
                .andExpect(jsonPath("$.errors[?(@.field=='buyer_remark')].code").value("REQUIRED"))
                .andExpect(jsonPath("$.errors[?(@.field=='nick_name')].code").value("LENGTH"));
    }

    @Test
    @DisplayName("缺少必填查询参数返回 40001，字段错误码 REQUIRED")
    void mapsMissingParameter() throws Exception {
        mockMvc.perform(get("/test/param"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("page_size"))
                .andExpect(jsonPath("$.errors[0].code").value("REQUIRED"));
    }

    @Test
    @DisplayName("请求体不是合法 JSON 返回 40002")
    void mapsUnreadableBody() throws Exception {
        mockMvc.perform(post("/test/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40002));
    }

    @Test
    @DisplayName("未知路径返回 40401")
    void mapsUnknownPath() throws Exception {
        mockMvc.perform(get("/api/v1/buyer/not-exists"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401));
    }

    @Test
    @DisplayName("其他 Spring MVC 4xx 异常（缺 Cookie）按客户端错误返回 40002，不按 50000 处理")
    void mapsOtherClientErrorsByStatus() throws Exception {
        mockMvc.perform(get("/test/cookie"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40002))
                .andExpect(jsonPath("$.message").value("请求格式错误"));
    }

    @Test
    @DisplayName("HTTP 方法不支持返回 40401")
    void mapsMethodNotSupported() throws Exception {
        mockMvc.perform(post("/test/ok"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401));
    }

    @Test
    @DisplayName("未预期异常返回 50000，响应不暴露异常信息与堆栈")
    void hidesUnexpectedException() throws Exception {
        MvcResult result = mockMvc.perform(get("/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(50000))
                .andExpect(jsonPath("$.message").value("系统繁忙，请稍后重试"))
                .andExpect(jsonPath("$.data").isEmpty())
                .andReturn();

        assertThat(result.getResponse().getContentAsString())
                .doesNotContain("select")
                .doesNotContain("IllegalStateException");
    }

    record MdcView(String requestId) {}

    record SampleView(String orderNo, String buyerRemark, OffsetDateTime paidAt) {}

    record SampleRequest(
            @NotBlank String buyerRemark, @Size(max = 6) String nickName) {}

    @RestController
    static class SampleController {

        @GetMapping("/test/ok")
        SampleView ok() {
            return new SampleView("2026112114350101", null, OffsetDateTime.parse("2026-11-21T06:35:12.789Z"));
        }

        @GetMapping("/test/mdc")
        MdcView mdc() {
            return new MdcView(MDC.get(RequestContext.MDC_REQUEST_ID));
        }

        @GetMapping("/test/biz")
        SampleView biz() {
            throw new BizException(ErrorCode.DATA_CHANGED);
        }

        @PostMapping("/test/validate")
        SampleRequest validate(@Valid @RequestBody SampleRequest request) {
            return request;
        }

        @GetMapping("/test/param")
        int param(@RequestParam("page_size") int pageSize) {
            return pageSize;
        }

        @GetMapping("/test/cookie")
        String cookie(@CookieValue("INK_B_SID") String sessionId) {
            return sessionId;
        }

        @GetMapping("/test/boom")
        SampleView boom() {
            throw new IllegalStateException("select * from secret");
        }
    }

    @TestConfiguration
    static class ClockTestConfig {

        @Bean
        Clock clock() {
            return MutableClock.at("2026-11-21T14:35:12");
        }
    }
}
