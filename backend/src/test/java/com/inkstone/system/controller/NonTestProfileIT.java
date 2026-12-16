package com.inkstone.system.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.redis.RedisEnvKeyCleaner;
import com.inkstone.common.web.ClientIpResolver;
import com.inkstone.common.web.TestDataResetGate;
import com.inkstone.integration.storage.local.DevPublicFileConfig;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.system.service.TechParamService;
import com.inkstone.system.service.TestDataResetService;
import com.inkstone.system.service.TestParamOverrideService;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * T-009 DoD：非 test profile（以 demo 为例）下测试辅助接口不存在——即使配置了令牌、请求也带着它，API-397 / 398 仍是 404 统一响应
 * （与任何不存在的路由一致），相关 Bean 均不装配。顺带验证 demo 的 P-18 = 200。
 */
@AutoConfigureMockMvc
@ActiveProfiles(value = "demo", inheritProfiles = false)
@TestPropertySource(properties = "inkstone.test-support.token=" + NonTestProfileIT.TOKEN)
class NonTestProfileIT extends IntegrationTestBase {

    static final String TOKEN = "it-demo-token";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TechParamService techParamService;

    @Test
    @DisplayName("T-009 DoD 非 test profile 下 API-397 / API-398 不存在（404）")
    void testSupportRoutesAbsent() throws Exception {
        mockMvc.perform(post("/api/v1/test-support/reset")
                        .header(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataset\":\"BASE\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401));
        mockMvc.perform(put("/api/v1/test-support/params/P-02")
                        .header(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"param_value\":\"2\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401));

        for (Class<?> testOnly : new Class<?>[] {
            TestSupportController.class,
            TestDataResetService.class,
            TestParamOverrideService.class,
            TestDataResetGate.class,
            RedisEnvKeyCleaner.class
        }) {
            assertThat(context.getBeanNamesForType(testOnly))
                    .as(testOnly.getSimpleName())
                    .isEmpty();
        }
    }

    @Test
    @DisplayName("T-010 DoD 非 dev profile 不注册 /files/pub/ 映射（由 Nginx 直出）")
    void publicFilesNotServed() throws Exception {
        assertThat(context.getBeanNamesForType(DevPublicFileConfig.class)).isEmpty();
        Path file = FILE_ROOT.resolve("public/non-dev-it.png");
        Files.createDirectories(file.getParent());
        Files.write(file, new byte[] {1});
        mockMvc.perform(get("/files/pub/non-dev-it.png"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401));
    }

    @Test
    @DisplayName("api.md 2.2 全部 profile 拒绝路径含 ; 或 % 的请求：404 + 40401（查询串不受影响）")
    void rejectsSemicolonAndPercentPaths() throws Exception {
        mockMvc.perform(get("/api/v1/common/dicts;jsessionid=1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401));
        mockMvc.perform(get(URI.create("/api/v1/common/%64icts")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401));
        mockMvc.perform(get(URI.create("/api/v1/common/dicts?types=ORDER_STATUS%2CCANCEL_REASON")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("REQ-001 规则 2 演示环境不发送真实短信：API-001 返回演示验证码")
    void demoReturnsDemoCode() throws Exception {
        // 时钟是真实的：不清理时，复用同一个库重跑会得到 10001 / 10002
        jdbc.update("DELETE FROM acc_sms_code WHERE phone = ?", "13800000030");
        mockMvc.perform(post("/api/v1/buyer/auth/sms-codes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"13800000030\",\"purpose\":\"BUYER_LOGIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.demo_code", matchesPattern("\\d{6}")));
    }

    @Test
    @DisplayName("database.md 5.16 / Q-01 演示环境 P-18 大模型月度预算 200 元")
    void demoLlmBudget() {
        assertThat(techParamService.llmMonthlyBudget()).isEqualByComparingTo(BigDecimal.valueOf(200));
    }
}
