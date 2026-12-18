package com.inkstone.account.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.account.domain.LoginMethod;
import com.inkstone.account.service.SeedPasswordService;
import com.inkstone.account.service.SessionService;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.security.SecureTokens;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.MutableClock;
import com.inkstone.support.SeedAccounts;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 商家 / 申请人登录与会话 API-017～021（REQ-002，api/account.md G01）。 */
@AutoConfigureMockMvc
@TestPropertySource(properties = {SeedAccounts.OPS_PASSWORD_PROPERTY, SeedAccounts.MERCHANT_PASSWORD_PROPERTY})
class MerchantAuthIT extends IntegrationTestBase {

    private static final String START = "2026-12-18T10:00:00";
    private static final String LOGIN_OPTIONS = "/api/v1/merchant/auth/login-options";
    private static final String SMS_CODES = "/api/v1/merchant/auth/sms-codes";
    private static final String LOGIN = "/api/v1/merchant/auth/login";
    private static final String LOGOUT = "/api/v1/merchant/auth/logout";
    private static final String ME = "/api/v1/merchant/auth/me";
    private static final String APPLICANT_PHONE = "13800000199";
    private static final String APPLICANT_PASSWORD = "it-applicant-Pass#1";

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

    @Autowired
    private SessionService sessionService;

    /** 数据库为全部集成测试共用：其他用例可能把种子恢复为未设置密码，每次先补写种子密码。 */
    @BeforeEach
    void setUp() {
        CLOCK.setTo(START);
        for (String table : List.of("acc_session", "acc_sms_code", "acc_login_guard")) {
            jdbc.update("DELETE FROM " + table);
        }
        seedPasswordService.writeMissing();
    }

    @AfterEach
    void restoreSeeds() {
        jdbc.update("DELETE FROM acc_merchant WHERE phone = ?", APPLICANT_PHONE);
        jdbc.update("UPDATE shop SET status = 'OPEN', frozen_reason = NULL, frozen_at = NULL WHERE id = 2");
        jdbc.update("UPDATE shop SET logo_file_id = NULL WHERE id = 1");
    }

    // ---- API-017 / 018 演示环境只允许密码登录 ----

    @Test
    @DisplayName("REQ-002-AC5 模拟短信环境：可用登录方式只有密码")
    void loginOptionsInMockSmsEnvironment() throws Exception {
        mockMvc.perform(get(LOGIN_OPTIONS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.methods.length()").value(1))
                .andExpect(jsonPath("$.data.methods[0]").value("PASSWORD"))
                .andExpect(jsonPath("$.data.is_sms_login_enabled").value(false));
    }

    @Test
    @DisplayName("REQ-002-AC5 测试工具绕过页面获取商家登录验证码 → 10011，不发送、不计次数；申请账号注册的验证码不受限")
    void smsCodeForLoginRejected() throws Exception {
        assertThat(code(json(post(SMS_CODES), smsCodeRequest(SeedAccounts.MERCHANT_MOSHIZHAI, "MERCHANT_LOGIN"))))
                .isEqualTo(10011);
        assertThat(rows("acc_sms_code")).isZero();

        mockMvc.perform(json(post(SMS_CODES), smsCodeRequest(APPLICANT_PHONE, "MERCHANT_REGISTER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resend_after_seconds").value(60))
                .andExpect(jsonPath("$.data.expires_at").value("2026-12-18T10:05:00+08:00"))
                .andExpect(jsonPath("$.data.demo_code").isString())
                .andExpect(jsonPath("$.data.phone_masked").value("138****0199"));
        assertThat(jdbc.queryForObject("SELECT purpose FROM acc_sms_code", String.class))
                .isEqualTo("MERCHANT_REGISTER");
    }

    @ParameterizedTest
    @ValueSource(strings = {"BUYER_LOGIN", "BUYER_PASSWORD", "MERCHANT_PASSWORD"})
    @DisplayName("API-018 用途不在白名单 → 40001 INVALID_ENUM")
    void smsCodePurposeWhitelist(String purpose) throws Exception {
        mockMvc.perform(json(post(SMS_CODES), smsCodeRequest(SeedAccounts.MERCHANT_MOSHIZHAI, purpose)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("purpose"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_ENUM"));
    }

    @Test
    @DisplayName("REQ-002-AC5 用预置商家手机号和验证码登录 → 10011，不计失败、不建会话")
    void smsLoginRejected() throws Exception {
        String body = "{\"login_method\":\"SMS\",\"phone\":\"%s\",\"code\":\"123456\"}"
                .formatted(SeedAccounts.MERCHANT_MOSHIZHAI);
        assertThat(code(json(post(LOGIN), body))).isEqualTo(10011);
        assertThat(rows("acc_login_guard")).isZero();
        assertThat(rows("acc_session")).isZero();
    }

    // ---- API-019 / 021 登录与当前身份 ----

    @Test
    @DisplayName("REQ-002-AC1 预置商家「墨石斋」密码登录：返回店铺名与状态，下发 INK_M_SID 会话 Cookie；当前身份相同")
    void merchantLogsIn() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(json(
                        post(LOGIN), passwordLogin(SeedAccounts.MERCHANT_MOSHIZHAI, SeedAccounts.MERCHANT_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.role").value("MERCHANT"))
                .andExpect(jsonPath("$.data.merchant_id").value(1))
                .andExpect(jsonPath("$.data.phone_masked").value("138****0101"))
                .andExpect(jsonPath("$.data.shop.shop_id").value(1))
                .andExpect(jsonPath("$.data.shop.shop_name").value("墨石斋"))
                .andExpect(jsonPath("$.data.shop.logo_url").isEmpty())
                .andExpect(jsonPath("$.data.shop.status").value("OPEN"))
                .andExpect(jsonPath("$.data.shop.cs_hours").value("每日 9:00–21:00"))
                .andExpect(jsonPath("$.data.shop.frozen_reason").isEmpty())
                .andExpect(jsonPath("$.data.shop.frozen_at").isEmpty())
                .andExpect(jsonPath("$.data.application").isEmpty())
                .andReturn()
                .getResponse();

        String token = response.getCookie("INK_M_SID").getValue();
        assertThat(setCookie(response, "INK_M_SID"))
                .contains("; Path=/api/v1/merchant", "; Secure", "; HttpOnly", "; SameSite=Lax")
                .doesNotContain("Max-Age", "Expires");
        assertThat(response.getContentAsString()).doesNotContain(token);

        Map<String, Object> session = jdbc.queryForMap("SELECT * FROM acc_session");
        assertThat(session.get("token_hash")).isEqualTo(SecureTokens.digest(token));
        assertThat(session.get("account_type")).isEqualTo("MERCHANT");
        assertThat(session.get("account_id")).isEqualTo(1L);
        assertThat(session.get("login_method")).isEqualTo("PASSWORD");
        assertThat(((Number) session.get("idle_timeout_minutes")).intValue()).isEqualTo(120);
        assertThat(session.get("expires_at").toString()).startsWith("2026-12-19T10:00");

        mockMvc.perform(get(ME).cookie(new Cookie("INK_M_SID", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MERCHANT"))
                .andExpect(jsonPath("$.data.shop.shop_name").value("墨石斋"));
    }

    @Test
    @DisplayName("店铺设置了 Logo：返回公开地址")
    void shopLogo() throws Exception {
        jdbc.update("UPDATE shop SET logo_file_id = 1 WHERE id = 1");
        mockMvc.perform(get(ME).cookie(loggedIn(SeedAccounts.MERCHANT_MOSHIZHAI)))
                .andExpect(jsonPath("$.data.shop.logo_url", startsWith("/files/pub/")))
                .andExpect(jsonPath("$.data.shop.logo_url", endsWith("p101-1.jpg")));
    }

    @Test
    @DisplayName("REQ-002 规则 4 店铺已冻结照常登录，返回冻结原因与时刻")
    void frozenShopLogsIn() throws Exception {
        jdbc.update("UPDATE shop SET status = 'FROZEN', frozen_reason = '资质过期', frozen_at = '2026-12-17 09:30:00'"
                + " WHERE id = 2");
        mockMvc.perform(json(
                        post(LOGIN), passwordLogin(SeedAccounts.MERCHANT_QINGSHIJU, SeedAccounts.MERCHANT_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MERCHANT"))
                .andExpect(jsonPath("$.data.shop.shop_name").value("青石居"))
                .andExpect(jsonPath("$.data.shop.status").value("FROZEN"))
                .andExpect(jsonPath("$.data.shop.frozen_reason").value("资质过期"))
                .andExpect(jsonPath("$.data.shop.frozen_at").value("2026-12-17T09:30:00+08:00"));
    }

    @Test
    @DisplayName("REQ-039 规则 4 没有店铺的账号以申请人身份登录：role=APPLICANT，shop 为 null")
    void applicantLogsIn() throws Exception {
        // 初始密码只写种子商家；入驻账号的密码在注册时设置（API-320），此处直接写哈希
        jdbc.update(
                "INSERT INTO acc_merchant (phone, password_hash) VALUES (?, ?)",
                APPLICANT_PHONE,
                new BCryptPasswordEncoder(4).encode(APPLICANT_PASSWORD));
        mockMvc.perform(json(post(LOGIN), passwordLogin(APPLICANT_PHONE, APPLICANT_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("APPLICANT"))
                .andExpect(jsonPath("$.data.phone_masked").value("138****0199"))
                .andExpect(jsonPath("$.data.shop").isEmpty())
                .andExpect(jsonPath("$.data.application").isEmpty());
    }

    @Test
    @DisplayName("REQ-002-AC2 运营账号名 + 运营密码登录商家后台 → 10009（不暴露账号类型），计 1 次失败")
    void opsAccountCannotLogIn() throws Exception {
        assertThat(code(json(post(LOGIN), passwordLogin(SeedAccounts.OPS_ADMIN, SeedAccounts.OPS_PASSWORD))))
                .isEqualTo(10009);
        assertThat(failCount(SeedAccounts.OPS_ADMIN)).isEqualTo(1);
        assertThat(rows("acc_session")).isZero();
    }

    @Test
    @DisplayName("REQ-002 异常「用买家账号登录商家后台」：手机号未开通商家账号 → 10010，计 1 次失败")
    void phoneWithoutMerchantAccount() throws Exception {
        assertThat(code(json(post(LOGIN), passwordLogin("13800000003", SeedAccounts.MERCHANT_PASSWORD))))
                .isEqualTo(10010);
        assertThat(failCount("13800000003")).isEqualTo(1);
    }

    @Test
    @DisplayName("密码错误 → 10009；第 5 次失败直接 10006，锁定期内正确密码也是 10006；登录成功清零失败计数")
    void wrongPasswordLocks() throws Exception {
        String phone = SeedAccounts.MERCHANT_MOSHIZHAI;
        for (int i = 0; i < 4; i++) {
            assertThat(code(json(post(LOGIN), passwordLogin(phone, "wrong-password"))))
                    .isEqualTo(10009);
        }
        mockMvc.perform(json(post(LOGIN), passwordLogin(phone, "wrong-password")))
                .andExpect(jsonPath("$.code").value(10006))
                .andExpect(jsonPath("$.data.minutes").value(15));
        assertThat(code(json(post(LOGIN), passwordLogin(phone, SeedAccounts.MERCHANT_PASSWORD))))
                .isEqualTo(10006);

        CLOCK.advance(Duration.ofMinutes(15));
        assertThat(code(json(post(LOGIN), passwordLogin(phone, SeedAccounts.MERCHANT_PASSWORD))))
                .isZero();
        assertThat(failCount(phone)).isZero();
    }

    @Test
    @DisplayName("architecture.md 13.26-4 密码在长度上限内但超过 72 字节（25 个汉字）→ 按不匹配返回 10009，计 1 次失败")
    void passwordOverBcryptLimit() throws Exception {
        String phone = SeedAccounts.MERCHANT_MOSHIZHAI;
        assertThat(code(json(post(LOGIN), passwordLogin(phone, "砚".repeat(25)))))
                .isEqualTo(10009);
        assertThat(failCount(phone)).isEqualTo(1);
    }

    @Test
    @DisplayName("种子账号未设置密码（password_hash 为 NULL）→ 10009")
    void accountWithoutPassword() throws Exception {
        jdbc.update("INSERT INTO acc_merchant (phone) VALUES (?)", APPLICANT_PHONE);
        assertThat(code(json(post(LOGIN), passwordLogin(APPLICANT_PHONE, "")))).isEqualTo(40001);
        assertThat(code(json(post(LOGIN), passwordLogin(APPLICANT_PHONE, SeedAccounts.MERCHANT_PASSWORD))))
                .isEqualTo(10009);
    }

    @Test
    @DisplayName("API-019 参数：缺少登录方式或手机号、密码登录缺少密码、登录方式不在白名单、手机号超过 32 个字 → 40001，不产生锁定记录")
    void loginParameters() throws Exception {
        assertField("{\"phone\":\"13800000101\",\"password\":\"x\"}", "login_method", "REQUIRED");
        assertField("{\"login_method\":\"PASSWORD\",\"password\":\"x\"}", "phone", "REQUIRED");
        assertField("{\"login_method\":\"PASSWORD\",\"phone\":\"13800000101\"}", "password", "REQUIRED");
        assertField("{\"login_method\":\"SMS\",\"phone\":\"13800000101\"}", "code", "REQUIRED");
        assertField("{\"login_method\":\"SMS\",\"phone\":\"13800000101\",\"code\":\"12345\"}", "code", "INVALID");
        assertField(
                "{\"login_method\":\"WECHAT\",\"phone\":\"13800000101\",\"password\":\"x\"}",
                "login_method",
                "INVALID_ENUM");
        assertField(passwordLogin("1".repeat(33), "x"), "phone", "LENGTH");
        assertField(passwordLogin(SeedAccounts.MERCHANT_MOSHIZHAI, "x".repeat(65)), "password", "LENGTH");
        assertField("{\"login_method\":\"PASSWORD\",\"phone\":13800000101,\"password\":\"x\"}", "phone", "INVALID");
        assertThat(rows("acc_login_guard")).isZero();
    }

    // ---- 三端隔离与空闲超时 ----

    @Test
    @DisplayName("REQ-002 规则 2 买家与运营的会话令牌不能用于商家接口 → 40101；未登录 → 40101")
    void otherClientSessionsRejected() throws Exception {
        String buyerToken = sessionService
                .open(OperatorType.BUYER, 1, LoginMethod.SMS, false, Duration.ofHours(24), null)
                .token();
        String opsToken = sessionService
                .open(OperatorType.OPS, 1, LoginMethod.PASSWORD, false, Duration.ofHours(24), Duration.ofHours(2))
                .token();
        for (Cookie cookie : List.of(
                new Cookie("INK_M_SID", buyerToken),
                new Cookie("INK_M_SID", opsToken),
                new Cookie("INK_B_SID", buyerToken),
                new Cookie("INK_O_SID", opsToken))) {
            mockMvc.perform(get(ME).cookie(cookie))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(40101));
        }
        mockMvc.perform(get(ME)).andExpect(jsonPath("$.code").value(40101));

        Cookie merchant = loggedIn(SeedAccounts.MERCHANT_MOSHIZHAI);
        mockMvc.perform(get("/api/v1/buyer/account/me").cookie(new Cookie("INK_B_SID", merchant.getValue())))
                .andExpect(jsonPath("$.data.is_logged_in").value(false));
        mockMvc.perform(get("/api/v1/ops/auth/me").cookie(new Cookie("INK_O_SID", merchant.getValue())))
                .andExpect(jsonPath("$.code").value(40101));
    }

    @Test
    @DisplayName("REQ-002-AC3 2 小时无操作后访问 → 40102；期间只有后台请求（X-Background-Request: 1）不续期")
    void idleTimeoutIgnoresBackgroundRequests() throws Exception {
        Cookie session = loggedIn(SeedAccounts.MERCHANT_MOSHIZHAI);
        for (int minutes = 10; minutes < 120; minutes += 10) {
            CLOCK.setTo(START);
            CLOCK.advance(Duration.ofMinutes(minutes));
            mockMvc.perform(background(get(ME).cookie(session))).andExpect(status().isOk());
        }
        CLOCK.setTo("2026-12-18T11:59:59");
        mockMvc.perform(background(get(ME).cookie(session))).andExpect(status().isOk());
        CLOCK.setTo("2026-12-18T12:00:00");
        mockMvc.perform(get(ME).cookie(session))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40102));
    }

    @Test
    @DisplayName("REQ-002 规则 5 2 小时内有主动操作即续期：最后一次操作起满 2 小时才过期")
    void activityExtendsIdleTimeout() throws Exception {
        Cookie session = loggedIn(SeedAccounts.MERCHANT_MOSHIZHAI);
        CLOCK.setTo("2026-12-18T11:30:00");
        mockMvc.perform(get(ME).cookie(session)).andExpect(status().isOk());
        CLOCK.setTo("2026-12-18T13:29:59");
        mockMvc.perform(get(ME).cookie(session)).andExpect(status().isOk());
        CLOCK.setTo("2026-12-18T15:29:00");
        mockMvc.perform(get(ME).cookie(session)).andExpect(status().isOk());
        CLOCK.setTo("2026-12-18T17:29:00");
        mockMvc.perform(get(ME).cookie(session)).andExpect(jsonPath("$.code").value(40102));
    }

    // ---- API-020 退出 ----

    @Test
    @DisplayName("API-020 退出：删除会话，以 Max-Age=0 清除 INK_M_SID，原令牌立即失效；未登录调用也成功")
    void logout() throws Exception {
        Cookie session = loggedIn(SeedAccounts.MERCHANT_MOSHIZHAI);
        MockHttpServletResponse response = mockMvc.perform(post(LOGOUT).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logged_out").value(true))
                .andReturn()
                .getResponse();
        assertThat(setCookie(response, "INK_M_SID")).startsWith("INK_M_SID=; Path=/api/v1/merchant; Max-Age=0;");
        assertThat(rows("acc_session")).isZero();
        mockMvc.perform(get(ME).cookie(session)).andExpect(jsonPath("$.code").value(40101));

        mockMvc.perform(post(LOGOUT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logged_out").value(true));
    }

    // ---- Origin 与日志 ----

    @Test
    @DisplayName("api.md 1.3 商家写接口（含登录）校验 Origin：允许来源与无来源通过，其他来源 40301 且不计失败；读接口不校验")
    void originCheckedOnMerchantEndpoints() throws Exception {
        String body = passwordLogin(SeedAccounts.MERCHANT_MOSHIZHAI, SeedAccounts.MERCHANT_PASSWORD);
        for (String path : List.of(LOGIN, "/api/v1//merchant/auth/login", "/api/v1/./merchant/auth/login")) {
            mockMvc.perform(json(post(path), body).header("Origin", "https://evil.example.com"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(40301));
        }
        mockMvc.perform(json(post(SMS_CODES), smsCodeRequest(APPLICANT_PHONE, "MERCHANT_REGISTER"))
                        .header("Origin", "null"))
                .andExpect(jsonPath("$.code").value(40301));
        assertThat(rows("acc_login_guard")).isZero();
        assertThat(rows("acc_sms_code")).isZero();

        assertThat(code(json(post(LOGIN), body).header("Origin", PUBLIC_BASE_URL)))
                .isZero();
        Cookie session = loggedIn(SeedAccounts.MERCHANT_MOSHIZHAI);
        mockMvc.perform(get(ME).cookie(session).header("Origin", "https://evil.example.com"))
                .andExpect(status().isOk());
        mockMvc.perform(post(LOGOUT).cookie(session).header("Referer", "https://evil.example.com/merchant"))
                .andExpect(jsonPath("$.code").value(40301));
    }

    @Test
    @DisplayName("NFR-006 日志（含 DEBUG 下的请求对象）不含密码、令牌与完整手机号")
    void logsContainNoSecrets() throws Exception {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        Map<Logger, Level> levels = Map.of(
                (Logger) LoggerFactory.getLogger("com.inkstone"), Level.DEBUG,
                (Logger) LoggerFactory.getLogger("org.springframework.web"), Level.DEBUG,
                (Logger) LoggerFactory.getLogger("com.inkstone.account.mapper"), Level.INFO,
                (Logger) LoggerFactory.getLogger("com.inkstone.shop.mapper"), Level.INFO);
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        root.addAppender(logs);
        levels.forEach(Logger::setLevel);
        Cookie session;
        try {
            code(json(post(LOGIN), passwordLogin(SeedAccounts.MERCHANT_MOSHIZHAI, "wrong-password")));
            session = loggedIn(SeedAccounts.MERCHANT_MOSHIZHAI);
            mockMvc.perform(get(ME).cookie(session)).andExpect(status().isOk());
            mockMvc.perform(post(LOGOUT).cookie(session)).andExpect(status().isOk());
        } finally {
            levels.keySet().forEach(logger -> logger.setLevel(null));
            root.detachAppender(logs);
        }
        List<String> messages = List.copyOf(logs.list).stream()
                .map(ILoggingEvent::getFormattedMessage)
                .toList();
        assertThat(messages).anyMatch(message -> message.contains("MerchantLoginRequest[loginMethod=PASSWORD"));
        for (String secret : List.of(
                SeedAccounts.MERCHANT_PASSWORD,
                "wrong-password",
                SeedAccounts.MERCHANT_MOSHIZHAI,
                session.getValue())) {
            assertThat(messages).noneMatch(message -> message.contains(secret));
        }
    }

    // ---- 工具 ----

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder background(MockHttpServletRequestBuilder request) {
        return request.header("X-Background-Request", "1");
    }

    private static String passwordLogin(String phone, String password) {
        return "{\"login_method\":\"PASSWORD\",\"phone\":\"%s\",\"password\":\"%s\"}".formatted(phone, password);
    }

    private static String smsCodeRequest(String phone, String purpose) {
        return "{\"phone\":\"%s\",\"purpose\":\"%s\"}".formatted(phone, purpose);
    }

    /** 用种子密码登录，返回会话 Cookie。 */
    private Cookie loggedIn(String phone) throws Exception {
        return mockMvc.perform(json(post(LOGIN), passwordLogin(phone, SeedAccounts.MERCHANT_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getCookie("INK_M_SID");
    }

    private void assertField(String body, String field, String fieldCode) throws Exception {
        mockMvc.perform(json(post(LOGIN), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value(field))
                .andExpect(jsonPath("$.errors[0].code").value(fieldCode));
    }

    /** 执行请求，返回响应中的业务码。 */
    private int code(MockHttpServletRequestBuilder request) throws Exception {
        String body = mockMvc.perform(request).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.code");
    }

    /** 响应中该 Cookie 的最后一条 {@code Set-Cookie}；没有时为 {@code null}。 */
    private static String setCookie(MockHttpServletResponse response, String name) {
        return response.getHeaders("Set-Cookie").stream()
                .filter(header -> header.startsWith(name + "="))
                .reduce((earlier, later) -> later)
                .orElse(null);
    }

    private int failCount(String loginKey) {
        return jdbc.queryForObject(
                "SELECT fail_count FROM acc_login_guard WHERE account_type = 'MERCHANT' AND login_key = ?",
                Integer.class,
                loginKey);
    }

    private int rows(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }
}
