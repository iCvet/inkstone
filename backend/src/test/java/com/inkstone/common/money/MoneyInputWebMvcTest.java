package com.inkstone.common.money;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.web.ApiResponses;
import com.inkstone.support.MutableClock;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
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

/** {@code @MoneyInput}：请求金额只接受最多 2 位小数的非负数字字符串（api.md 1.7、coding-standards 6-8）。 */
@WebMvcTest(controllers = MoneyInputWebMvcTest.MoneySampleController.class)
@Import({
    ApiResponses.class,
    com.inkstone.common.web.WebMvcConfig.class,
    MoneyInputWebMvcTest.ClockTestConfig.class,
    MoneyInputWebMvcTest.MoneySampleController.class
})
class MoneyInputWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"\"6800\", 6800.00", "\"6800.5\", 6800.50", "\"0.01\", 0.01", "\"9999999999.99\", 9999999999.99"})
    @DisplayName("请求体金额字符串通过，出参为 2 位小数字符串")
    void acceptsMoneyStrings(String json, String expected) throws Exception {
        mockMvc.perform(post("/test/money")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refund_amount\":" + json + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.refund_amount").value(expected));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(
            strings = {
                "6800",
                "6800.5",
                "\"1e3\"",
                "\"-1\"",
                "\"\"",
                "\"1.234\"",
                "\" 6800\"",
                "\"12345678901\"",
                "true"
            })
    @DisplayName("JSON 数字、科学计数法、负号、空串、超过 2 位小数 → 40001，field 为金额字段，code=INVALID")
    void rejectsInvalidMoney(String json) throws Exception {
        mockMvc.perform(post("/test/money")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refund_amount\":" + json + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.data").isEmpty())
                .andExpect(jsonPath("$.errors[0].field").value("refund_amount"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID"));
    }

    @Test
    @DisplayName("嵌套数组中的金额字段报 JSON 路径")
    void reportsNestedPath() throws Exception {
        mockMvc.perform(post("/test/money/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"refund_amount\":\"1\"},{\"refund_amount\":2}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("items[1].refund_amount"));
    }

    @Test
    @DisplayName("JSON null 交给 @NotNull 等约束，不由 @MoneyInput 拒绝")
    void nullIsLeftToConstraints() throws Exception {
        mockMvc.perform(post("/test/money")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refund_amount\":null}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("未标注 @MoneyInput 的 BigDecimal 保持 Jackson 默认行为（接受 JSON 数字）")
    void unannotatedBigDecimalUnaffected() throws Exception {
        mockMvc.perform(post("/test/money")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refund_amount\":\"1\",\"plain\":1.5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.plain").value("1.50"));
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"6800, 6800.00", "6800.5, 6800.50"})
    @DisplayName("查询参数金额同规则：合法值通过")
    void acceptsQueryMoney(String value, String expected) throws Exception {
        mockMvc.perform(get("/test/money").param("min_price", value))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(expected));
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"1e3", "-1", "", "1.234", "abc"})
    @DisplayName("查询参数金额同规则：科学计数法、负号、空串、超过 2 位小数 → 40001")
    void rejectsQueryMoney(String value) throws Exception {
        mockMvc.perform(get("/test/money").param("min_price", value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("min_price"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID"));
    }

    @Test
    @DisplayName("可选查询参数缺省时为 null，不报错")
    void optionalQueryMoneyAbsent() throws Exception {
        mockMvc.perform(get("/test/money/optional")).andExpect(status().isOk());
    }

    record RefundRequest(@MoneyInput BigDecimal refundAmount, BigDecimal plain) {}

    record BatchRequest(List<RefundRequest> items) {}

    @RestController
    static class MoneySampleController {

        @PostMapping("/test/money")
        RefundRequest echo(@RequestBody RefundRequest request) {
            return request;
        }

        @PostMapping("/test/money/batch")
        int batch(@RequestBody BatchRequest request) {
            return request.items().size();
        }

        @GetMapping("/test/money")
        BigDecimal query(@MoneyInput @RequestParam("min_price") BigDecimal minPrice) {
            return minPrice;
        }

        @GetMapping("/test/money/optional")
        boolean optional(@MoneyInput @RequestParam(name = "min_price", required = false) BigDecimal minPrice) {
            return minPrice == null;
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
