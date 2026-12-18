package com.inkstone.account.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.account.service.SeedPasswordService;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.MutableClock;
import com.inkstone.support.SeedAccounts;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 运营登录与会话 API-022～024（REQ-002，api/account.md G01）。 */
@AutoConfigureMockMvc
@TestPropertySource(properties = {SeedAccounts.OPS_PASSWORD_PROPERTY, SeedAccounts.MERCHANT_PASSWORD_PROPERTY})
class OpsAuthIT extends IntegrationTestBase {

    private static final String START = "2026-12-18T10:00:00";
    private static final String LOGIN = "/api/v1/ops/auth/login";
    private static final String LOGOUT = "/api/v1/ops/auth/logout";
    private static final String ME = "/api/v1/ops/auth/me";

    private static final MutableClock CLOCK = MutableClock.at(START);

    @TestBean
    private Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SeedPasswordService seedPasswordService;

    @BeforeEach
    void setUp() {
        CLOCK.setTo(START);
        for (String table : List.of("acc_session", "acc_login_guard")) {
            jdbc.update("DELETE FROM " + table);
        }
        seedPasswordService.writeMissing();
    }

    @Test
    @DisplayName("REQ-002 预置运营账号登录：返回账号与显示名，下发 INK_O_SID 会话 Cookie（空闲 2 小时）；当前身份相同")
    void opsLogsIn() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(
                        json(post(LOGIN), login(SeedAccounts.OPS_ADMIN, SeedAccounts.OPS_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ops_id").value(1))
                .andExpect(jsonPath("$.data.username").value("admin"))
                .andExpect(jsonPath("$.data.display_name").value("运营管理员（admin）"))
                .andReturn()
                .getResponse();
        Cookie session = response.getCookie("INK_O_SID");
        assertThat(setCookie(response))
                .contains("; Path=/api/v1/ops", "; Secure", "; HttpOnly", "; SameSite=Lax")
                .doesNotContain("Max-Age", "Expires");
        assertThat(response.getContentAsString()).doesNotContain(session.getValue());

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM acc_session");
        assertThat(row.get("account_type")).isEqualTo("OPS");
        assertThat(row.get("login_method")).isEqualTo("PASSWORD");
        assertThat(((Number) row.get("idle_timeout_minutes")).intValue()).isEqualTo(120);

        mockMvc.perform(get(ME).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("admin"))
                .andExpect(jsonPath("$.data.display_name").value("运营管理员（admin）"));
    }

    @Test
    @DisplayName("REQ-002 异常「用商家账号登录运营后台」：商家手机号 + 商家密码 → 10009，计 1 次失败")
    void merchantAccountCannotLogIn() throws Exception {
        assertThat(code(json(post(LOGIN), login(SeedAccounts.MERCHANT_MOSHIZHAI, SeedAccounts.MERCHANT_PASSWORD))))
                .isEqualTo(10009);
        assertThat(failCount(SeedAccounts.MERCHANT_MOSHIZHAI)).isEqualTo(1);
        assertThat(rows("acc_session")).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"wrong-password", " it-ops-Pass#1"})
    @DisplayName("密码错误 → 10009；密码按原样比对")
    void wrongPassword(String password) throws Exception {
        assertThat(code(json(post(LOGIN), login(SeedAccounts.OPS_ADMIN, password))))
                .isEqualTo(10009);
    }

    @Test
    @DisplayName("账号名不存在、大小写不同 → 10009；账号名首尾空白去除后登录")
    void usernameMatching() throws Exception {
        assertThat(code(json(post(LOGIN), login("nobody", SeedAccounts.OPS_PASSWORD))))
                .isEqualTo(10009);
        assertThat(code(json(post(LOGIN), login("ADMIN", SeedAccounts.OPS_PASSWORD))))
                .isEqualTo(10009);
        assertThat(code(json(post(LOGIN), login(" admin ", SeedAccounts.OPS_PASSWORD))))
                .isZero();
    }

    @Test
    @DisplayName("P-11 第 5 次失败直接 10006，锁定期内正确密码也是 10006")
    void locksAfterFiveFailures() throws Exception {
        for (int i = 0; i < 4; i++) {
            assertThat(code(json(post(LOGIN), login(SeedAccounts.OPS_ADMIN, "wrong"))))
                    .isEqualTo(10009);
        }
        mockMvc.perform(json(post(LOGIN), login(SeedAccounts.OPS_ADMIN, "wrong")))
                .andExpect(jsonPath("$.code").value(10006))
                .andExpect(jsonPath("$.data.minutes").value(15));
        assertThat(code(json(post(LOGIN), login(SeedAccounts.OPS_ADMIN, SeedAccounts.OPS_PASSWORD))))
                .isEqualTo(10006);
    }

    @Test
    @DisplayName("architecture.md 13.26-3 大小写不同的账号名与原账号共用失败计数：ADMIN 失败 4 次后 admin 再失败 1 次即锁定")
    void caseVariantsShareGuard() throws Exception {
        for (int i = 0; i < 4; i++) {
            assertThat(code(json(post(LOGIN), login("ADMIN", "wrong")))).isEqualTo(10009);
        }
        assertThat(rows("acc_login_guard")).isEqualTo(1);
        assertThat(code(json(post(LOGIN), login(SeedAccounts.OPS_ADMIN, "wrong"))))
                .isEqualTo(10006);
    }

    @Test
    @DisplayName("architecture.md 13.26-4 密码在 32 个字内但超过 72 字节（25 个汉字）→ 按不匹配返回 10009，计 1 次失败")
    void passwordOverBcryptLimit() throws Exception {
        assertThat(code(json(post(LOGIN), login(SeedAccounts.OPS_ADMIN, "砚".repeat(25)))))
                .isEqualTo(10009);
        assertThat(failCount(SeedAccounts.OPS_ADMIN)).isEqualTo(1);
    }

    @Test
    @DisplayName("T-012 DoD 账号名超过 32 个字（按码点）→ 40001 LENGTH，不产生锁定记录；32 个字正常进入登录")
    void usernameTooLong() throws Exception {
        mockMvc.perform(json(post(LOGIN), login("a".repeat(33), "x")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("username"))
                .andExpect(jsonPath("$.errors[0].code").value("LENGTH"));
        mockMvc.perform(json(post(LOGIN), login("砚".repeat(16) + "😀".repeat(17), "x")))
                .andExpect(jsonPath("$.errors[0].code").value("LENGTH"));
        assertThat(rows("acc_login_guard")).isZero();

        assertThat(code(json(post(LOGIN), login("😀".repeat(32), "x")))).isEqualTo(10009);
        assertThat(rows("acc_login_guard")).isEqualTo(1);
    }

    @Test
    @DisplayName("API-022 参数：缺少账号名 / 密码、密码超过 32 个字、类型不符 → 40001")
    void loginParameters() throws Exception {
        assertField("{\"password\":\"x\"}", "username", "REQUIRED");
        assertField("{\"username\":\"admin\"}", "password", "REQUIRED");
        assertField(login("admin", "x".repeat(33)), "password", "LENGTH");
        assertField("{\"username\":\"   \",\"password\":\"x\"}", "username", "LENGTH");
        assertField("{\"username\":123,\"password\":\"x\"}", "username", "INVALID");
        assertThat(rows("acc_login_guard")).isZero();
    }

    @Test
    @DisplayName("REQ-002-AC4 未登录访问运营接口 → 40101；商家会话令牌不能用于运营接口")
    void requiresOpsSession() throws Exception {
        mockMvc.perform(get(ME))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
        Cookie merchant = mockMvc.perform(json(
                        post("/api/v1/merchant/auth/login"),
                        "{\"login_method\":\"PASSWORD\",\"phone\":\"%s\",\"password\":\"%s\"}"
                                .formatted(SeedAccounts.MERCHANT_MOSHIZHAI, SeedAccounts.MERCHANT_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("INK_M_SID");
        mockMvc.perform(get(ME).cookie(new Cookie("INK_O_SID", merchant.getValue())))
                .andExpect(jsonPath("$.code").value(40101));
    }

    @Test
    @DisplayName("REQ-002-AC3 运营端 2 小时无操作后访问 → 40102；期间只有后台请求（X-Background-Request: 1）不续期")
    void idleTimeoutIgnoresBackgroundRequests() throws Exception {
        Cookie session = loggedIn();
        for (String time : List.of("2026-12-18T10:30:00", "2026-12-18T11:30:00", "2026-12-18T11:59:59")) {
            CLOCK.setTo(time);
            mockMvc.perform(get(ME).cookie(session).header("X-Background-Request", "1"))
                    .andExpect(status().isOk());
        }
        CLOCK.setTo("2026-12-18T12:00:00");
        mockMvc.perform(get(ME).cookie(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40102));
    }

    @Test
    @DisplayName("REQ-002 规则 5 运营端有主动操作即续期：最后一次操作起满 2 小时才过期")
    void activityExtendsIdleTimeout() throws Exception {
        Cookie session = loggedIn();
        CLOCK.setTo("2026-12-18T11:30:00");
        mockMvc.perform(get(ME).cookie(session)).andExpect(status().isOk());
        CLOCK.setTo("2026-12-18T13:29:59");
        mockMvc.perform(get(ME).cookie(session)).andExpect(status().isOk());
        CLOCK.setTo("2026-12-18T15:30:00");
        mockMvc.perform(get(ME).cookie(session)).andExpect(jsonPath("$.code").value(40102));
    }

    @Test
    @DisplayName("API-023 退出：以 Max-Age=0 清除 INK_O_SID，原令牌立即失效；未登录调用也成功")
    void logout() throws Exception {
        Cookie session = loggedIn();
        MockHttpServletResponse response = mockMvc.perform(post(LOGOUT).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logged_out").value(true))
                .andReturn()
                .getResponse();
        assertThat(setCookie(response)).startsWith("INK_O_SID=; Path=/api/v1/ops; Max-Age=0;");
        mockMvc.perform(get(ME).cookie(session)).andExpect(jsonPath("$.code").value(40101));
        mockMvc.perform(post(LOGOUT)).andExpect(jsonPath("$.data.logged_out").value(true));
    }

    @Test
    @DisplayName("api.md 1.3 运营写接口（含登录）校验 Origin：其他来源 40301 且不计失败；允许来源通过")
    void originCheckedOnOpsEndpoints() throws Exception {
        String body = login(SeedAccounts.OPS_ADMIN, SeedAccounts.OPS_PASSWORD);
        for (String path : List.of(LOGIN, "/api//v1/ops/auth/login", "/api/v1/ops/./auth/login")) {
            mockMvc.perform(json(post(path), body).header("Origin", "https://evil.example.com"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(40301));
        }
        assertThat(rows("acc_login_guard")).isZero();
        assertThat(code(json(post(LOGIN), body).header("Origin", PUBLIC_BASE_URL)))
                .isZero();
    }

    // ---- 工具 ----

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String login(String username, String password) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password);
    }

    private Cookie loggedIn() throws Exception {
        return mockMvc.perform(json(post(LOGIN), login(SeedAccounts.OPS_ADMIN, SeedAccounts.OPS_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("INK_O_SID");
    }

    private void assertField(String body, String field, String fieldCode) throws Exception {
        mockMvc.perform(json(post(LOGIN), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].code").value(fieldCode));
    }

    private int code(MockHttpServletRequestBuilder request) throws Exception {
        String body = mockMvc.perform(request).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.code");
    }

    private static String setCookie(MockHttpServletResponse response) {
        return response.getHeaders("Set-Cookie").stream()
                .filter(header -> header.startsWith("INK_O_SID="))
                .reduce((earlier, later) -> later)
                .orElse(null);
    }

    private int failCount(String loginKey) {
        return jdbc.queryForObject(
                "SELECT fail_count FROM acc_login_guard WHERE account_type = 'OPS' AND login_key = ?",
                Integer.class,
                loginKey);
    }

    private int rows(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }
}
