package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import com.inkstone.support.MutableClock;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** 全局异常处理器：结构化 data、40001 字段错误、框架层错误归类（coding-standards 4.1.1、api.md 1.4 / 2.2 / 2.5）。 */
@WebMvcTest(controllers = GlobalExceptionHandlerWebMvcTest.ErrorSampleController.class)
@Import({
    ApiResponses.class,
    GlobalExceptionHandlerWebMvcTest.ClockTestConfig.class,
    GlobalExceptionHandlerWebMvcTest.ErrorSampleController.class
})
class GlobalExceptionHandlerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final Logger handlerLogger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @BeforeEach
    void attachAppender() {
        logs.start();
        handlerLogger.addAppender(logs);
    }

    @AfterEach
    void detachAppender() {
        handlerLogger.detachAppender(logs);
    }

    @Test
    @DisplayName("REQ-033-AC5 18413 带 data.complete_method，HTTP 409，无 errors 字段")
    void bizExceptionWithDataKey() throws Exception {
        mockMvc.perform(get("/test/errors/completed"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(18413))
                .andExpect(jsonPath("$.message").value("订单已完成"))
                .andExpect(jsonPath("$.data.complete_method").value("AUTO_CONFIRMED"))
                .andExpect(jsonPath("$.errors").doesNotExist());
        assertThat(errorLogs()).isEmpty();
    }

    @Test
    @DisplayName("18011 data.problem_items 中 record 按 snake_case 输出，金额为 2 位小数字符串，null 不省略")
    void bizExceptionWithRecordList() throws Exception {
        String body = mockMvc.perform(get("/test/errors/items-invalid"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(18011))
                .andExpect(jsonPath("$.data.problem_items", hasSize(2)))
                .andExpect(jsonPath("$.data.problem_items[0].sku_id").value(5001))
                .andExpect(jsonPath("$.data.problem_items[0].problem").value("LOCKED"))
                .andExpect(jsonPath("$.data.problem_items[1].current_price").value("6900.00"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body).contains("{\"sku_id\":5001,\"problem\":\"LOCKED\",\"available\":null,\"current_price\":null}");
    }

    @Test
    @DisplayName("文案占位符用 data 渲染：18003「库存不足，当前仅剩 3 件」，data.available = 3")
    void rendersMessageFromData() throws Exception {
        mockMvc.perform(get("/test/errors/stock"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("库存不足，当前仅剩 3 件"))
                .andExpect(jsonPath("$.data.available").value(3));
    }

    @Test
    @DisplayName("api.md 2.4 invalidField → 40001 只带 errors，data 为 null")
    void invalidFieldHasErrorsAndNullData() throws Exception {
        String body = mockMvc.perform(get("/test/errors/invalid-field"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("reason"))
                .andExpect(jsonPath("$.errors[0].code").value("REQUIRED"))
                .andExpect(jsonPath("$.errors[0].message").value("请选择售后原因"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body).contains("\"data\":null");
    }

    @Test
    @DisplayName("data 出现未声明的键：记 ERROR 日志，但照常返回原业务码（不变成 50000）")
    void undeclaredKeyIsLoggedButCodeKept() throws Exception {
        mockMvc.perform(get("/test/errors/undeclared-key"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(18413))
                .andExpect(jsonPath("$.data.surprise").value("x"));

        assertThat(errorLogs()).singleElement().asString().contains("18413").contains("surprise");
    }

    @Test
    @DisplayName("缺少占位符键：记 ERROR 日志，文案保留占位符，仍返回原业务码")
    void missingPlaceholderIsLoggedButCodeKept() throws Exception {
        mockMvc.perform(get("/test/errors/missing-placeholder"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(18003))
                .andExpect(jsonPath("$.message").value("库存不足，当前仅剩 {available} 件"))
                .andExpect(jsonPath("$.data").isEmpty());

        assertThat(errorLogs()).singleElement().asString().contains("available");
    }

    @Test
    @DisplayName("请求体字段类型错误 → 40001 + JSON 路径（含数组下标）+ INVALID")
    void bodyFieldTypeMismatchHasJsonPath() throws Exception {
        String body = mockMvc.perform(post("/test/errors/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"sku_id\":\"abc\",\"quantity\":1}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("items[0].sku_id"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID"))
                .andExpect(jsonPath("$.errors[0].message").value("格式不正确"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body).contains("\"data\":null");
    }

    @Test
    @DisplayName("时间不是 api.md 1.6 格式 → 40001 + 字段 INVALID")
    void bodyTimeFormatMismatch() throws Exception {
        mockMvc.perform(post("/test/errors/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[],\"deliver_before\":\"2026/11/21\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("deliver_before"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID"));
    }

    @ParameterizedTest(name = "status = {0}")
    @ValueSource(strings = {"\"UNKNOWN\"", "\"pending_payment\"", "0", "\"0\""})
    @DisplayName("请求体枚举值不在白名单（含小写、数字下标）→ 40001 + INVALID_ENUM")
    void bodyEnumNotInWhitelist(String value) throws Exception {
        mockMvc.perform(post("/test/errors/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[],\"status\":" + value + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("status"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_ENUM"));
    }

    @Test
    @DisplayName("查询参数枚举值不在白名单 → 40001 + INVALID_ENUM")
    void queryEnumNotInWhitelist() throws Exception {
        mockMvc.perform(get("/test/errors/by-status").param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("status"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_ENUM"));
    }

    @ParameterizedTest(name = "body = {0}")
    @ValueSource(strings = {"{bad", "", "[]", "\"text\""})
    @DisplayName("JSON 语法错误、空体、顶层类型不对 → 40002")
    void unreadableBodyIsFormatError(String content) throws Exception {
        mockMvc.perform(post("/test/errors/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(content))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40002))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    @DisplayName("未知字段忽略，不报错")
    void unknownFieldsAreIgnored() throws Exception {
        mockMvc.perform(post("/test/errors/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[],\"whatever\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    @DisplayName("应用内 multipart 超过上传上限 → 41301 / 413")
    void maxUploadSizeExceeded() throws Exception {
        mockMvc.perform(get("/test/errors/upload-too-large"))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.code").value(41301))
                .andExpect(jsonPath("$.message").value("文件过大"));
    }

    @Test
    @DisplayName("Content-Type 不被接受（415）→ 40002 / 400，记 WARN")
    void unsupportedMediaTypeIsFormatError() throws Exception {
        mockMvc.perform(post("/test/errors/order")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40002));

        assertThat(logs.list).anyMatch(event -> event.getLevel() == Level.WARN);
    }

    @Test
    @DisplayName("内置约束用通用文案；自定义 message 原样输出；@FieldErrorCode 声明的分册专用码")
    void constraintCodesAndMessages() throws Exception {
        mockMvc.perform(post("/test/errors/ship")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tracking_no\":\"12\",\"remark\":\"超过五个字的备注\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(3)))
                .andExpect(
                        jsonPath("$.errors[?(@.field=='express_company')].code").value("REQUIRED"))
                .andExpect(jsonPath("$.errors[?(@.field=='express_company')].message")
                        .value("请选择快递公司"))
                .andExpect(jsonPath("$.errors[?(@.field=='tracking_no')].code").value("PATTERN"))
                .andExpect(
                        jsonPath("$.errors[?(@.field=='tracking_no')].message").value("运单号需为 6–30 位字母或数字"))
                .andExpect(jsonPath("$.errors[?(@.field=='remark')].code").value("LENGTH"))
                .andExpect(jsonPath("$.errors[?(@.field=='remark')].message").value("长度不符合要求"));
    }

    @Test
    @DisplayName("响应 Content-Type 为 JSON")
    void errorResponseIsJson() throws Exception {
        mockMvc.perform(get("/test/errors/completed"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    private List<ILoggingEvent> errorLogs() {
        return logs.list.stream()
                .filter(event -> event.getLevel() == Level.ERROR)
                .toList();
    }

    enum SampleStatus {
        PENDING_PAYMENT,
        SHIPPED
    }

    record ProblemItem(Long skuId, String problem, Integer available, BigDecimal currentPrice) {}

    record OrderItemRequest(Long skuId, Integer quantity) {}

    record OrderRequest(List<OrderItemRequest> items, SampleStatus status, OffsetDateTime deliverBefore) {}

    @Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD})
    @Retention(RetentionPolicy.RUNTIME)
    @Constraint(validatedBy = {})
    @ReportAsSingleViolation
    @Pattern(regexp = "^[A-Za-z0-9]{6,30}$")
    @FieldErrorCode("PATTERN")
    @interface TrackingNo {
        String message() default "运单号需为 6–30 位字母或数字";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};
    }

    record ShipRequest(
            @NotNull(message = "请选择快递公司") String expressCompany,
            @TrackingNo String trackingNo,
            @Size(max = 5) String remark) {}

    @RestController
    static class ErrorSampleController {

        @GetMapping("/test/errors/completed")
        void completed() {
            throw BizException.of(ErrorCode.TRADE_ORDER_COMPLETED).with("complete_method", "AUTO_CONFIRMED");
        }

        @GetMapping("/test/errors/items-invalid")
        void itemsInvalid() {
            throw BizException.of(ErrorCode.TRADE_ORDER_ITEMS_INVALID)
                    .with(
                            "problem_items",
                            List.of(
                                    new ProblemItem(5001L, "LOCKED", null, null),
                                    new ProblemItem(5203L, "PRICE_CHANGED", null, new BigDecimal("6900"))));
        }

        @GetMapping("/test/errors/stock")
        void stock() {
            throw BizException.of(ErrorCode.TRADE_STOCK_INSUFFICIENT).with("available", 3);
        }

        @GetMapping("/test/errors/invalid-field")
        void invalidField() {
            throw BizException.invalidField("reason", FieldErrorItem.REQUIRED, "请选择售后原因");
        }

        @GetMapping("/test/errors/undeclared-key")
        void undeclaredKey() {
            throw BizException.of(ErrorCode.TRADE_ORDER_COMPLETED)
                    .with("complete_method", "BUYER_CONFIRMED")
                    .with("surprise", "x");
        }

        @GetMapping("/test/errors/missing-placeholder")
        void missingPlaceholder() {
            throw BizException.of(ErrorCode.TRADE_STOCK_INSUFFICIENT);
        }

        @PostMapping("/test/errors/order")
        int order(@RequestBody OrderRequest request) {
            return request.items().size();
        }

        @GetMapping("/test/errors/by-status")
        String byStatus(@RequestParam("status") SampleStatus status) {
            return status.name();
        }

        @GetMapping("/test/errors/upload-too-large")
        void uploadTooLarge() {
            throw new MaxUploadSizeExceededException(110L * 1024 * 1024);
        }

        @PostMapping("/test/errors/ship")
        int ship(@Valid @RequestBody ShipRequest request) {
            return 1;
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
