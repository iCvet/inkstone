package com.inkstone.common.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.money.MoneyInput;
import com.inkstone.common.web.ApiResponses;
import com.inkstone.support.MutableClock;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 请求体标量类型不做宽松转换（api.md 2.2：字段类型不符 → 40001 {@code INVALID}，T-012 V1.12）。 */
@WebMvcTest(controllers = StrictJsonCoercionWebMvcTest.SampleController.class)
@Import({
    ApiResponses.class,
    JacksonConfig.class,
    StrictJsonCoercionWebMvcTest.ClockConfig.class,
    StrictJsonCoercionWebMvcTest.SampleController.class
})
class StrictJsonCoercionWebMvcTest {

    private static final String URL = "/api/v1/common/sample/strict";

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest(name = "{0}")
    @CsvSource(
            delimiter = '|',
            value = {
                "字符串字段传整数 | {\"text\": 13800000001} | text",
                "字符串字段传小数 | {\"text\": 1.5} | text",
                "字符串字段传布尔 | {\"text\": true} | text",
                "布尔字段传 1 | {\"flag\": 1} | flag",
                "布尔字段传 0 | {\"flag\": 0} | flag",
                "布尔字段传字符串 | {\"flag\": \"true\"} | flag",
                "整数字段传字符串 | {\"count\": \"3\"} | count",
                "整数字段传小数 | {\"count\": 3.5} | count",
                "整数字段传 3.0 | {\"count\": 3.0} | count",
                "整数字段传布尔 | {\"count\": true} | count",
                "整数字段传空串 | {\"count\": \"\"} | count",
                "长整数字段传字符串 | {\"id\": \"7\"} | id",
                "小数字段传布尔 | {\"ratio\": true} | ratio",
                "金额字段传数字 | {\"amount\": 12.5} | amount",
                "金额字段传整数 | {\"amount\": 12} | amount",
                "数组元素类型不符 | {\"names\": [\"a\", 2]} | names[1]"
            })
    @DisplayName("标量类型不符 → 40001，field 为 JSON 路径、code = INVALID")
    void rejectsScalarCoercion(String description, String body, String field) throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID"));
    }

    @Test
    @DisplayName("类型正确的值照常接受；整数传给小数字段不算宽松转换；null 照常为 null")
    void acceptsDeclaredTypes() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"138\", \"flag\": false, \"count\": 3, \"id\": 7, \"ratio\": 1,"
                                + " \"names\": [\"a\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.text").value("138"))
                .andExpect(jsonPath("$.data.flag").value(false))
                .andExpect(jsonPath("$.data.count").value(3))
                .andExpect(jsonPath("$.data.id").value(7))
                .andExpect(jsonPath("$.data.ratio").value("1.00"));
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"amount\": \"12.50\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.amount").value("12.50"));
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"text\": null, \"count\": null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.text").isEmpty())
                .andExpect(jsonPath("$.data.count").isEmpty());
    }

    @Test
    @DisplayName("coding-standards 6-8 未标注 @MoneyInput 的 BigDecimal 接受字符串（本应用把 BigDecimal 写成字符串，须能读回）")
    void bigDecimalAcceptsString() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"ratio\": \"0.5\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ratio").value("0.50"));
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"ratio\": \"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("ratio"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID"));
    }

    @RestController
    static class SampleController {

        record SampleRequest(
                String text,
                Boolean flag,
                Integer count,
                Long id,
                BigDecimal ratio,
                @MoneyInput BigDecimal amount,
                List<String> names) {}

        @PostMapping(URL)
        SampleRequest strict(@RequestBody SampleRequest request) {
            return request;
        }
    }

    @TestConfiguration
    static class ClockConfig {

        @Bean
        Clock clock() {
            return MutableClock.at("2026-12-18T10:00:00");
        }
    }
}
