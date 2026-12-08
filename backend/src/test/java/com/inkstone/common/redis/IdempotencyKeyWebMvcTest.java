package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.web.ApiResponses;
import com.inkstone.common.web.GlobalExceptionHandler;
import com.inkstone.support.MutableClock;
import java.time.Clock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

/** Idempotency-Key 只作用于声明了 {@link IdempotencyKey} 参数的接口（api.md 1.8、coding-standards 6-1）。 */
@WebMvcTest(controllers = IdempotencyKeyWebMvcTest.TestController.class)
@Import({
    ApiResponses.class,
    IdempotencyKeyWebMvcTest.ClockTestConfig.class,
    IdempotencyKeyWebMvcTest.TestController.class
})
class IdempotencyKeyWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestController controller;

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

    @ParameterizedTest(name = "[{index}] \"{0}\" → {1}")
    @CsvSource(
            nullValues = "NONE",
            value = {"NONE, REQUIRED", "'', REQUIRED", "abc, INVALID", "0f8e7a1c2b3d4e5f8a9b0c1d2e3f4a5b, INVALID"})
    @DisplayName("api.md 1.8 声明的接口：缺头 / 空 / 非 UUID → 40001，field = Idempotency-Key")
    void declaredEndpointValidatesHeader(String header, String code) throws Exception {
        mockMvc.perform(withHeader(post("/test/declared"), header))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.errors[0].field").value("Idempotency-Key"))
                .andExpect(jsonPath("$.errors[0].code").value(code));
    }

    @Test
    @DisplayName("api.md 1.8 声明的接口：合法 UUID 解析为小写键")
    void declaredEndpointAcceptsUuid() throws Exception {
        mockMvc.perform(post("/test/declared").header(IdempotencyKey.HEADER, "0F8E7A1C-2B3D-4E5F-8A9B-0C1D2E3F4A5B"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.value").value("0f8e7a1c-2b3d-4e5f-8a9b-0c1d2e3f4a5b"));
    }

    @ParameterizedTest(name = "[{index}] \"{0}\"")
    @CsvSource(
            nullValues = "NONE",
            value = {"NONE", "''", "abc", "not-a-uuid"})
    @DisplayName("api.md 1.8 未声明的写接口：带非法头或不带头都正常处理，不返回 40001")
    void undeclaredEndpointIgnoresHeader(String header) throws Exception {
        mockMvc.perform(withHeader(post("/test/undeclared"), header))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.value").value("done"));
    }

    @Test
    @DisplayName("api.md 1.8 业务成功但首次结果序列化失败 → 50000、记 ERROR，占位已删除")
    void unwritableResultReturnsSystemErrorAndReleasesPlaceholder() throws Exception {
        mockMvc.perform(post("/test/unwritable").header(IdempotencyKey.HEADER, "0f8e7a1c-2b3d-4e5f-8a9b-0c1d2e3f4a5b"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(50000))
                .andExpect(jsonPath("$.data").isEmpty());

        assertThat(controller.store.values).isEmpty();
        assertThat(logs.list).anySatisfy(event -> assertThat(event.getLevel()).isEqualTo(Level.ERROR));
    }

    private static MockHttpServletRequestBuilder withHeader(MockHttpServletRequestBuilder builder, String header) {
        return header == null ? builder : builder.header(IdempotencyKey.HEADER, header);
    }

    record Echo(String value) {}

    @RestController
    static class TestController {

        final IdempotentExecutorTest.MapStore store = new IdempotentExecutorTest.MapStore();

        private final IdempotentExecutor executor = new IdempotentExecutor(
                store, new RedisKeys("test"), JsonMapper.builder().build());

        @PostMapping("/test/unwritable")
        IdempotentExecutorTest.Unwritable unwritable(IdempotencyKey idempotencyKey) {
            return executor.execute(
                    "buyer",
                    7,
                    idempotencyKey,
                    IdempotentExecutorTest.Unwritable.class,
                    () -> new IdempotentExecutorTest.Unwritable("x"));
        }

        @PostMapping("/test/declared")
        Echo declared(IdempotencyKey idempotencyKey) {
            return new Echo(idempotencyKey.value());
        }

        @PostMapping("/test/undeclared")
        Echo undeclared() {
            return new Echo("done");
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
