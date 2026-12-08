package com.inkstone.common.text;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.web.ApiResponses;
import com.inkstone.support.MutableClock;
import jakarta.validation.Valid;
import java.time.Clock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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

/** 码点长度注解经全局异常处理得到 40001 + 字段级错误码 LENGTH（api.md 1.4）。 */
@WebMvcTest(controllers = CodePointLengthWebMvcTest.NameController.class)
@Import({
    ApiResponses.class,
    CodePointLengthWebMvcTest.ClockTestConfig.class,
    CodePointLengthWebMvcTest.NameController.class
})
class CodePointLengthWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("NFR-017 超过上限 → 40001，code=LENGTH，通用文案；分册文案通过 message 覆盖")
    void reportsLength() throws Exception {
        mockMvc.perform(post("/test/name")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nick_name\":\"𠮷𠮷𠮷𠮷𠮷𠮷\",\"remark\":\"\u3000\u3000\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[?(@.field=='nick_name')].code").value("LENGTH"))
                .andExpect(jsonPath("$.errors[?(@.field=='nick_name')].message").value("长度不符合要求"))
                .andExpect(jsonPath("$.errors[?(@.field=='remark')].code").value("LENGTH"))
                .andExpect(jsonPath("$.errors[?(@.field=='remark')].message").value("备注为 1–3 个字"));
    }

    @Test
    @DisplayName("NFR-017 5 个扩展区汉字（UTF-16 为 10）在上限 5 以内，通过")
    void acceptsExtendedHan() throws Exception {
        mockMvc.perform(post("/test/name")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nick_name\":\"𠮷𠮷𠮷𠮷𠮷\",\"remark\":\" 端 \"}"))
                .andExpect(status().isOk());
    }

    record NameRequest(
            @CodePointLength(max = 5) String nickName,

            @CodePointLength(min = 1, max = 3, message = "备注为 1–3 个字")
            String remark) {}

    @RestController
    static class NameController {

        @PostMapping("/test/name")
        NameRequest echo(@Valid @RequestBody NameRequest request) {
            return request;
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
