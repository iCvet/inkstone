package com.inkstone.system.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.event.EventQueue;
import com.inkstone.common.event.EventQueuePurger;
import com.inkstone.common.event.EventTopology;
import com.inkstone.common.event.OutboxRelay;
import com.inkstone.common.web.ClientIpResolver;
import com.inkstone.common.web.TestDataResetGate;
import com.inkstone.db.SeedDataIT;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.system.domain.ParamCode;
import com.inkstone.system.service.ParamService;
import com.inkstone.system.service.TechParamService;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** 测试辅助接口 API-397 / API-398 在 test profile 下的行为（api/system.md 第 1 节，T-009 DoD）。 */
@AutoConfigureMockMvc
@TestPropertySource(properties = "inkstone.test-support.token=" + TestSupportIT.TOKEN)
class TestSupportIT extends IntegrationTestBase {

    static final String TOKEN = "it-test-support-token";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private AmqpAdmin amqpAdmin;

    @Autowired
    private ParamService paramService;

    @Autowired
    private TechParamService techParamService;

    @Autowired
    private TestDataResetGate gate;

    @Autowired
    private OutboxRelay outboxRelay;

    @MockitoSpyBean
    private EventQueuePurger queuePurger;

    /** 其他集成测试共用这个库：每个用例结束都恢复为 DEMO 种子状态。 */
    @AfterEach
    void restoreSeeds() throws Exception {
        reset("{\"dataset\":\"DEMO\"}").andExpect(status().isOk());
    }

    @Test
    @DisplayName("api/system.md 第 1 节 令牌缺失或不符：HTTP 404、无响应体（方法不符、路由不存在同样如此）")
    void rejectsWithoutValidToken() throws Exception {
        for (var request : List.of(
                post("/api/v1/test-support/reset"),
                post("/api/v1/test-support/reset").header(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, "wrong"),
                get("/api/v1/test-support/reset"),
                put("/api/v1/test-support/params/P-02")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"param_value\":\"2\"}"),
                get("/api/v1/test-support/nope"))) {
            mockMvc.perform(request)
                    .andExpect(status().isNotFound())
                    .andExpect(content().string(""));
        }
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT param_value FROM sys_param WHERE code = 'P-02'", BigDecimal.class))
                .isEqualByComparingTo("14400");
    }

    @Test
    @DisplayName("API-397 DEMO 重置：业务表恢复为种子行数（与 SeedDataIT 一致）、其他表清空、参数覆盖与 Redis 键、队列消息清除")
    void resetsToDemoSeeds() throws Exception {
        String deadLetterQueue = EventTopology.deadLetterQueue(EventQueue.NOTICE.queueName());
        jdbcTemplate.update(
                "INSERT INTO sys_operation_log (operator_type, operator_name, action, target_type, target_id,"
                        + " created_at) VALUES ('SYSTEM', '系统', 'SHOP_FREEZE', 'SHOP', 1, NOW())");
        jdbcTemplate.update("DELETE FROM prd_sku WHERE id = 1101");
        overrideParam("P-02", "2").andExpect(status().isOk());
        overrideParam("P-11", "1").andExpect(status().isOk());
        redis.opsForValue().set("ink:test:it:reset-probe", "1");
        rabbitTemplate.convertAndSend("", deadLetterQueue, "probe");
        int historyRows = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM flyway_schema_history", Integer.class);

        reset("{\"dataset\":\"DEMO\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.dataset").value("DEMO"))
                .andExpect(jsonPath("$.data.fixtures").isEmpty())
                .andExpect(jsonPath("$.data.clock_now").isString())
                .andExpect(jsonPath("$.data.reset_at").isString())
                .andExpect(jsonPath("$.data.duration_ms").isNumber());

        assertThat(countRows(SeedDataIT.EXPECTED_ROWS.keySet())).isEqualTo(SeedDataIT.EXPECTED_ROWS);
        assertThat(count("sys_operation_log")).isZero();
        assertThat(count("flyway_schema_history")).isEqualTo(historyRows);
        assertThat(paramService.getDuration(ParamCode.P02)).isEqualTo(Duration.ofMinutes(14400));
        assertThat(techParamService.loginLockDuration()).isEqualTo(Duration.ofMinutes(15));
        assertThat(redis.hasKey("ink:test:it:reset-probe")).isFalse();
        assertThat(amqpAdmin.getQueueInfo(deadLetterQueue).getMessageCount()).isZero();
    }

    @Test
    @DisplayName("API-397 BASE 只执行 base 种子（参数、行政区划、运营账号），demo 表为空；请求体可省略（缺省 DEMO）")
    void resetsToBaseSeeds() throws Exception {
        reset("{\"dataset\":\"BASE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dataset").value("BASE"));

        Map<String, Integer> expected = new LinkedHashMap<>();
        SeedDataIT.EXPECTED_ROWS.keySet().forEach(table -> expected.put(table, 0));
        expected.put("sys_param", 8);
        expected.put("sys_region", 38);
        expected.put("acc_ops", 2);
        assertThat(countRows(expected.keySet())).isEqualTo(expected);

        mockMvc.perform(post("/api/v1/test-support/reset").header(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dataset").value("DEMO"));
        assertThat(count("prd_product")).isEqualTo(SeedDataIT.EXPECTED_ROWS.get("prd_product"));
    }

    @Test
    @DisplayName("API-397 dataset 不在白名单 → 40001 field = dataset，不执行重置")
    void rejectsUnknownDataset() throws Exception {
        jdbcTemplate.update("DELETE FROM prd_sku WHERE id = 1101");

        reset("{\"dataset\":\"FULL\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("dataset"));
        assertThat(count("prd_sku")).isEqualTo(SeedDataIT.EXPECTED_ROWS.get("prd_sku") - 1);
    }

    @Test
    @DisplayName("T-009 DoD 重置期间其他请求（含另一次重置）返回 HTTP 503 + 50301")
    void rejectsRequestsDuringReset() throws Exception {
        assertThat(gate.tryEnter()).isTrue();
        try {
            mockMvc.perform(get("/api/v1/common/dicts"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.code").value(50301));
            reset("{}")
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.code").value(50301));
        } finally {
            gate.exit();
        }
        mockMvc.perform(get("/api/v1/common/dicts")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("API-398 P-01～P-09 更新 sys_param、提交后删缓存，不受可调范围限制（同步放宽 min/max）、不写操作日志")
    void overridesStoredParams() throws Exception {
        assertThat(paramService.getDuration(ParamCode.P02)).isEqualTo(Duration.ofMinutes(14400));

        overrideParam("P-02", "2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("P-02"))
                .andExpect(jsonPath("$.data.item").value(nullValue()))
                .andExpect(jsonPath("$.data.param_value").value("2"));
        overrideParam("P-01", "999").andExpect(status().isOk());

        assertThat(paramService.getDuration(ParamCode.P02)).isEqualTo(Duration.ofMinutes(2));
        assertThat(paramService.getDuration(ParamCode.P01)).isEqualTo(Duration.ofMinutes(999));
        assertThat(jdbcTemplate.queryForObject("SELECT max_value FROM sys_param WHERE code = 'P-01'", BigDecimal.class))
                .isEqualByComparingTo("999");
        assertThat(count("sys_operation_log")).isZero();
    }

    @Test
    @DisplayName("API-398 V1.7 P-10 / P-11 按 item 覆盖子项（P-10 重发间隔按秒、P-11 缺省锁定时长），P-13 按秒，响应回显 item")
    void overridesTechParamItems() throws Exception {
        overrideParam("P-10", "daily_limit", "2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("P-10"))
                .andExpect(jsonPath("$.data.item").value("daily_limit"))
                .andExpect(jsonPath("$.data.param_value").value("2"));
        overrideParam("P-10", "resend_interval", "5").andExpect(status().isOk());
        overrideParam("P-11", "1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.item").value("lock_duration"));
        overrideParam("P-11", "max_failures", "2").andExpect(status().isOk());
        overrideParam("P-13", "3")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.item").value(nullValue()));

        assertThat(techParamService.smsCode().dailyLimit()).isEqualTo(2);
        assertThat(techParamService.smsCode().resendInterval()).isEqualTo(Duration.ofSeconds(5));
        assertThat(techParamService.loginLockDuration()).isEqualTo(Duration.ofMinutes(1));
        assertThat(techParamService.loginMaxFailures()).isEqualTo(2);
        assertThat(techParamService.guideTimeout()).isEqualTo(Duration.ofSeconds(3));
    }

    @Test
    @DisplayName("API-398 非正整数、不可覆盖的编码（P-07 / P-12 / P-18）、P-10 缺 item → 40001")
    void rejectsInvalidOverride() throws Exception {
        overrideParam("P-02", "1.5")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("param_value"));
        for (String code : List.of("P-07", "P-12", "P-18")) {
            overrideParam(code, "2")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("code"));
        }
        overrideParam("P-10", "2")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("item"));
        assertThat(techParamService.llmMonthlyBudget()).isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("CR-T-009 问题 1 / api.md 2.2 路径参数与百分号编码的变体无令牌：404，不执行重置（库未清空）")
    void pathVariantsCannotResetWithoutToken() throws Exception {
        jdbcTemplate.update("DELETE FROM prd_sku WHERE id = 1101");

        for (var request : List.of(
                post("/api/v1/test-support;a=b/reset"),
                post("/api/v1;x/test-support/reset"),
                post(URI.create("/api/v1/%74est-support/reset")),
                post(URI.create("/api/v1/test%2Dsupport/reset")),
                put("/api/v1/test-support;x=1/params/P-02"))) {
            mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content("{\"param_value\":\"2\"}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value(40401));
        }

        assertThat(count("prd_sku")).isEqualTo(SeedDataIT.EXPECTED_ROWS.get("prd_sku") - 1);
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT param_value FROM sys_param WHERE code = 'P-02'", BigDecimal.class))
                .isEqualByComparingTo("14400");
    }

    @Test
    @DisplayName("CR-T-009 问题 5 某一步失败：HTTP 500、code = 50000、data.failed_step；闸门已释放、投递器已恢复")
    void failedStepResponse() throws Exception {
        assertThat(outboxRelay.isRunning()).isTrue();
        doThrow(new IllegalStateException("broker unreachable"))
                .doCallRealMethod()
                .when(queuePurger)
                .purgeAll();

        reset("{\"dataset\":\"DEMO\"}")
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(50000))
                .andExpect(jsonPath("$.data.failed_step").value("6: IllegalStateException: broker unreachable"));

        assertThat(gate.isResetting()).isFalse();
        assertThat(gate.inFlight()).isZero();
        assertThat(outboxRelay.isRunning()).isTrue();
        mockMvc.perform(get("/api/v1/common/dicts")).andExpect(status().isOk());
    }

    private ResultActions reset(String body) throws Exception {
        return mockMvc.perform(post("/api/v1/test-support/reset")
                .header(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions overrideParam(String code, String value) throws Exception {
        return overrideParam(code, null, value);
    }

    private ResultActions overrideParam(String code, String item, String value) throws Exception {
        String itemJson = item == null ? "" : ",\"item\":\"" + item + "\"";
        return mockMvc.perform(put("/api/v1/test-support/params/{code}", code)
                .header(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"param_value\":\"" + value + "\"" + itemJson + "}"));
    }

    private Map<String, Integer> countRows(Iterable<String> tables) {
        Map<String, Integer> actual = new LinkedHashMap<>();
        tables.forEach(table -> actual.put(table, count(table)));
        return actual;
    }

    private int count(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }
}
