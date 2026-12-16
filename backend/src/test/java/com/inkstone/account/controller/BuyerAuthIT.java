package com.inkstone.account.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.security.SecureTokens;
import com.inkstone.integration.ExternalServiceException;
import com.inkstone.integration.sms.SmsDelivery;
import com.inkstone.integration.sms.SmsPort;
import com.inkstone.integration.sms.mock.MockSmsSender;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.MutableClock;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 买家验证码登录与会话接口 API-001 / 002 / 006 / 007 / 008（REQ-001，api/account.md G01）。 */
@AutoConfigureMockMvc
class BuyerAuthIT extends IntegrationTestBase {

    private static final String START = "2026-11-21T10:00:00";
    private static final String SMS_CODES = "/api/v1/buyer/auth/sms-codes";
    private static final String SMS_LOGIN = "/api/v1/buyer/auth/sms-login";
    private static final String LOGOUT = "/api/v1/buyer/auth/logout";
    private static final String ME = "/api/v1/buyer/account/me";
    private static final String PROFILE = "/api/v1/buyer/account/profile";
    private static final int THREADS = 8;

    private static final MutableClock CLOCK = MutableClock.at(START);
    private static final StubSms SMS = new StubSms();

    @TestBean
    private Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @TestBean
    private SmsPort smsPort;

    static SmsPort smsPort() {
        return SMS;
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanAccounts() {
        CLOCK.setTo(START);
        for (String table : List.of("acc_buyer", "acc_session", "acc_sms_code", "acc_login_guard")) {
            jdbc.update("DELETE FROM " + table);
        }
    }

    @AfterEach
    void resetSms() {
        SMS.behavior = new MockSmsSender();
    }

    // ---- API-001 获取验证码 ----

    @Test
    @DisplayName("REQ-001-AC2 获取验证码：返回 6 位演示验证码、5 分钟有效、60 秒后可重发；库中只存带密钥的哈希")
    void sendsCode() throws Exception {
        String body = mockMvc.perform(json(post(SMS_CODES), codeRequest("13800000003")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.resend_after_seconds").value(60))
                .andExpect(jsonPath("$.data.expires_at").value("2026-11-21T10:05:00+08:00"))
                .andExpect(jsonPath("$.data.demo_code", matchesPattern("\\d{6}")))
                .andExpect(jsonPath("$.data.phone_masked").value("138****0003"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String demoCode = JsonPath.read(body, "$.data.demo_code");

        Map<String, Object> row = jdbc.queryForMap("SELECT * FROM acc_sms_code WHERE phone = '13800000003'");
        assertThat((String) row.get("code_hash")).matches("[0-9a-f]{64}").isNotEqualTo(SecureTokens.digest(demoCode));
        assertThat(row.get("purpose")).isEqualTo("BUYER_LOGIN");
        assertThat(row.get("used_at")).isNull();
    }

    @Test
    @DisplayName("REQ-001-AC2 60 秒内重复获取 → 10001 与剩余秒数，不产生新验证码；满 60 秒可再次获取")
    void enforcesResendInterval() throws Exception {
        sendCode("13800000003");
        CLOCK.advance(Duration.ofSeconds(59));
        mockMvc.perform(json(post(SMS_CODES), codeRequest("13800000003")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(10001))
                .andExpect(jsonPath("$.data.retry_after_seconds").value(1));
        assertThat(codeRows("13800000003")).isEqualTo(1);

        CLOCK.advance(Duration.ofSeconds(1));
        sendCode("13800000003");
    }

    @Test
    @DisplayName("REQ-001-AC5 当日第 10 次可获取、第 11 次 → 10002；北京时间次日 0 点起重新计")
    void enforcesDailyLimit() throws Exception {
        CLOCK.setTo("2026-11-21T23:30:00");
        for (int i = 0; i < 10; i++) {
            sendCode("13800000006");
            CLOCK.advance(Duration.ofSeconds(61));
        }
        assertThat(code(json(post(SMS_CODES), codeRequest("13800000006")))).isEqualTo(10002);
        assertThat(codeRows("13800000006")).isEqualTo(10);
        // 只限该手机号
        sendCode("13800000009");

        CLOCK.setTo("2026-11-22T00:00:00");
        sendCode("13800000006");
    }

    @Test
    @DisplayName("REQ-001 异常表：发送失败 → 10501，不写记录、不计次数、不占用 60 秒间隔，可立即重试")
    void sendFailureLeavesNoTrace() throws Exception {
        SMS.behavior = (phone, code) -> {
            throw new ExternalServiceException("provider timeout");
        };
        mockMvc.perform(json(post(SMS_CODES), codeRequest("13800000003")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(10501))
                .andExpect(jsonPath("$.message").value("验证码发送失败，请稍后重试"));
        assertThat(codeRows("13800000003")).isZero();

        resetSms();
        sendCode("13800000003");
    }

    @Test
    @DisplayName("短信适配器不给演示验证码（真实短信服务）时 demo_code 为 null")
    void noDemoCodeFromRealProvider() throws Exception {
        SMS.behavior = (phone, code) -> new SmsDelivery(null);
        mockMvc.perform(json(post(SMS_CODES), codeRequest("13800000003")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.demo_code").isEmpty());
    }

    @Test
    @DisplayName("同一手机号并发获取：前一个请求正在发送时，后一个 → 10001，只发送一条")
    void concurrentSendsDeliverOnce() throws Exception {
        CountDownLatch sending = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        SMS.behavior = (phone, code) -> {
            sending.countDown();
            await(release);
            return new SmsDelivery(code);
        };
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<Integer> first = pool.submit(() -> code(json(post(SMS_CODES), codeRequest("13800000003"))));
            try {
                await(sending);
                mockMvc.perform(json(post(SMS_CODES), codeRequest("13800000003")))
                        .andExpect(jsonPath("$.code").value(10001))
                        .andExpect(jsonPath("$.data.retry_after_seconds").value(60));
            } finally {
                release.countDown();
            }
            assertThat(first.get()).isZero();
        }
        assertThat(codeRows("13800000003")).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1380000000", "138000000011", "23800000001", "1380000000a", "", " 13800000001"})
    @DisplayName("手机号格式错误 → 40001 PHONE_FORMAT「请输入正确的手机号」，不写记录")
    void rejectsMalformedPhone(String phone) throws Exception {
        mockMvc.perform(json(post(SMS_CODES), codeRequest(phone)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("phone"))
                .andExpect(jsonPath("$.errors[0].code").value("PHONE_FORMAT"))
                .andExpect(jsonPath("$.errors[0].message").value("请输入正确的手机号"));
        assertThat(rows("acc_sms_code")).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"MERCHANT_LOGIN", "BUYER_PASSWORD", "NOPE", "0"})
    @DisplayName("用途不在本接口当前支持的范围 → 40001 INVALID_ENUM，不发送")
    void rejectsOtherPurposes(String purpose) throws Exception {
        mockMvc.perform(json(post(SMS_CODES), "{\"phone\":\"13800000003\",\"purpose\":\"" + purpose + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("purpose"))
                .andExpect(jsonPath("$.errors[0].code").value("INVALID_ENUM"));
        assertThat(rows("acc_sms_code")).isZero();
    }

    // ---- API-002 验证码登录 ----

    @Test
    @DisplayName("REQ-001-AC1 未注册手机号验证码登录：自动注册「砚友0001」并登录；令牌只在 Cookie 中")
    void registersAndLogsIn() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(
                        json(post(SMS_LOGIN), loginRequest("13800000001", sendCode("13800000001"), true, false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.is_new_buyer").value(true))
                .andExpect(jsonPath("$.data.buyer.nickname").value("砚友0001"))
                .andExpect(jsonPath("$.data.buyer.phone_masked").value("138****0001"))
                .andExpect(jsonPath("$.data.buyer.has_password").value(false))
                .andExpect(jsonPath("$.data.session_expires_at").value("2026-11-22T10:00:00+08:00"))
                .andReturn()
                .getResponse();

        String token = sessionCookie(response).getValue();
        assertThat(setCookie(response, "INK_B_SID"))
                .contains("; Path=/api/v1/buyer", "; Secure", "; HttpOnly", "; SameSite=Lax")
                .doesNotContain("Max-Age", "Expires");
        assertThat(response.getContentAsString()).doesNotContain(token);

        Map<String, Object> session = jdbc.queryForMap("SELECT * FROM acc_session");
        assertThat(session.get("token_hash")).isEqualTo(SecureTokens.digest(token));
        assertThat(session.get("account_type")).isEqualTo("BUYER");
        assertThat(session.get("login_method")).isEqualTo("SMS");
        assertThat(jdbc.queryForObject("SELECT agreement_accepted_at FROM acc_buyer", String.class))
                .startsWith("2026-11-21 10:00:00");

        mockMvc.perform(get(ME).cookie(sessionCookie(response)))
                .andExpect(jsonPath("$.data.is_logged_in").value(true))
                .andExpect(jsonPath("$.data.buyer.nickname").value("砚友0001"))
                .andExpect(jsonPath("$.data.session.expires_at").value("2026-11-22T10:00:00+08:00"))
                .andExpect(jsonPath("$.data.session.is_remember").value(false))
                .andExpect(jsonPath("$.data.session.is_desktop").value(false));
    }

    @Test
    @DisplayName("REQ-001 规则 7「7 天内免登录」：会话与 Cookie 有效期 7 天")
    void remembersForSevenDays() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(
                        json(post(SMS_LOGIN), loginRequest("13800000001", sendCode("13800000001"), true, true)))
                .andExpect(jsonPath("$.data.session_expires_at").value("2026-11-28T10:00:00+08:00"))
                .andReturn()
                .getResponse();
        assertThat(setCookie(response, "INK_B_SID")).contains("; Max-Age=604800;");

        CLOCK.setTo("2026-11-28T09:59:59");
        mockMvc.perform(get(ME).cookie(sessionCookie(response)))
                .andExpect(jsonPath("$.data.session.is_remember").value(true));
        CLOCK.setTo("2026-11-28T10:00:00");
        mockMvc.perform(get(ME).cookie(sessionCookie(response)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.is_logged_in").value(false));
    }

    @Test
    @DisplayName("REQ-001-AC3 验证码满 5 分钟 → 10004，不注册、不登录、计 1 次失败；此前有效")
    void rejectsExpiredCode() throws Exception {
        String expired = sendCode("13800000004");
        CLOCK.advance(Duration.ofMinutes(5));
        MockHttpServletResponse response = mockMvc.perform(
                        json(post(SMS_LOGIN), loginRequest("13800000004", expired, true, false)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(10004))
                .andExpect(jsonPath("$.message").value("验证码已过期，请重新获取"))
                .andReturn()
                .getResponse();
        assertThat(setCookie(response, "INK_B_SID")).isNull();
        assertThat(buyerRows("13800000004")).isZero();
        assertThat(failCount("13800000004")).isEqualTo(1);

        String fresh = sendCode("13800000004");
        CLOCK.advance(Duration.ofSeconds(299));
        mockMvc.perform(json(post(SMS_LOGIN), loginRequest("13800000004", fresh, true, false)))
                .andExpect(jsonPath("$.data.is_new_buyer").value(true));
    }

    @Test
    @DisplayName("REQ-001-AC3 只认最近一次获取的验证码：旧验证码 → 10003；用过的再用 → 10003，也不回退到更早的")
    void onlyLatestCodeWorksOnce() throws Exception {
        String first = sendCode("13800000005");
        CLOCK.advance(Duration.ofSeconds(61));
        String second = sendCodeOtherThan("13800000005", first);

        assertThat(login("13800000005", first)).isEqualTo(10003);
        assertThat(login("13800000005", second)).isZero();
        assertThat(login("13800000005", second)).isEqualTo(10003);
        assertThat(login("13800000005", first)).isEqualTo(10003);
    }

    @Test
    @DisplayName("验证码不能用于其他手机号；从未获取过验证码的手机号 → 10003")
    void codeBoundToPhone() throws Exception {
        String code = sendCode("13800000005");
        assertThat(login("13800000007", code)).isEqualTo(10003);
        assertThat(login("13800000005", code)).isZero();
    }

    @Test
    @DisplayName("REQ-001-AC1 规则 5 未注册且未同意协议 → 10005：不注册、不计失败、不消费验证码；已注册账号不要求")
    void requiresAgreementOnlyForRegistration() throws Exception {
        String code = sendCode("13800000007");
        mockMvc.perform(json(post(SMS_LOGIN), loginRequest("13800000007", code, false, false)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(10005));
        assertThat(buyerRows("13800000007")).isZero();
        assertThat(failCount("13800000007")).isZero();

        mockMvc.perform(json(post(SMS_LOGIN), loginRequest("13800000007", code, true, false)))
                .andExpect(jsonPath("$.data.is_new_buyer").value(true));

        CLOCK.advance(Duration.ofSeconds(61));
        mockMvc.perform(json(post(SMS_LOGIN), loginRequest("13800000007", sendCode("13800000007"), false, false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.is_new_buyer").value(false));
        assertThat(buyerRows("13800000007")).isEqualTo(1);
    }

    @Test
    @DisplayName("REQ-001-AC8 未注册手机号连续 5 次验证码错误 → 锁定 15 分钟：期间可获取验证码但不能登录，到期后恢复")
    void locksAfterFiveFailures() throws Exception {
        String code = sendCode("13800000001");
        for (int i = 0; i < 4; i++) {
            assertThat(login("13800000001", wrong(code))).isEqualTo(10003);
        }
        mockMvc.perform(json(post(SMS_LOGIN), loginRequest("13800000001", wrong(code), true, false)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(10006))
                .andExpect(jsonPath("$.message").value("失败次数过多，请 15 分钟后再试"))
                .andExpect(jsonPath("$.data.locked_until").value("2026-11-21T10:15:00+08:00"))
                .andExpect(jsonPath("$.data.minutes").value(15));

        CLOCK.setTo("2026-11-21T10:14:30");
        String duringLock = sendCode("13800000001");
        assertThat(codeRows("13800000001")).isEqualTo(2);
        mockMvc.perform(json(post(SMS_LOGIN), loginRequest("13800000001", duringLock, true, false)))
                .andExpect(jsonPath("$.code").value(10006))
                .andExpect(jsonPath("$.data.minutes").value(1));
        assertThat(buyerRows("13800000001")).isZero();

        CLOCK.setTo("2026-11-21T10:15:00");
        assertThat(login("13800000001", duringLock)).isZero();
        assertThat(failCount("13800000001")).isZero();
    }

    @Test
    @DisplayName("REQ-001-AC8 成功登录清零失败计数：4 次失败 + 成功后，再失败 4 次仍不锁定")
    void successResetsFailureCount() throws Exception {
        for (int round = 0; round < 2; round++) {
            String code = sendCode("13800000001");
            for (int i = 0; i < 4; i++) {
                assertThat(login("13800000001", wrong(code))).isEqualTo(10003);
            }
            assertThat(login("13800000001", code)).isZero();
            CLOCK.advance(Duration.ofSeconds(61));
        }
    }

    @Test
    @DisplayName("并发首次登录（同一手机号、同一验证码）：只成功一次，只注册一个账号、建一个会话，没有 5xx")
    void concurrentRegistrationSucceedsOnce() throws Exception {
        String code = sendCode("13800000001");
        Map<Integer, Integer> results = concurrently(() -> login("13800000001", code));

        // 最先执行的一个成功，其余 7 个验证码已用：4 次 10003，第 5 次起锁定
        assertThat(results).isEqualTo(Map.of(0, 1, 10003, 4, 10006, 3));
        assertThat(buyerRows("13800000001")).isEqualTo(1);
        assertThat(rows("acc_session")).isEqualTo(1);
    }

    @Test
    @DisplayName("并发失败计数不丢失：8 个并发错误恰好 4 次 10003，其余 10006")
    void concurrentFailuresAreAllCounted() throws Exception {
        String code = sendCode("13800000001");
        Map<Integer, Integer> results = concurrently(() -> login("13800000001", wrong(code)));

        assertThat(results).isEqualTo(Map.of(10003, 4, 10006, 4));
        assertThat(failCount("13800000001")).isEqualTo(5);
    }

    @Test
    @DisplayName("登录成功后更换令牌：不沿用请求带来的令牌（防会话固定），同一账号的其他会话仍有效")
    void issuesNewTokenOnEveryLogin() throws Exception {
        Cookie planted = new Cookie("INK_B_SID", "planted-by-attacker");
        Cookie first = loggedIn("13800000001", planted);
        assertThat(first.getValue()).isNotEqualTo(planted.getValue());
        mockMvc.perform(get(ME).cookie(planted))
                .andExpect(jsonPath("$.data.is_logged_in").value(false));

        CLOCK.advance(Duration.ofSeconds(61));
        Cookie second = loggedIn("13800000001", first);
        assertThat(second.getValue()).isNotEqualTo(first.getValue());
        for (Cookie session : List.of(first, second)) {
            mockMvc.perform(get(ME).cookie(session))
                    .andExpect(jsonPath("$.data.is_logged_in").value(true));
        }
    }

    @ParameterizedTest(name = "{1}")
    @CsvSource(
            delimiter = '|',
            value = {
                "code | {\"phone\":\"13800000001\",\"code\":\"12345\",\"agree_terms\":true}",
                "code | {\"phone\":\"13800000001\",\"code\":\"12345a\",\"agree_terms\":true}",
                "phone | {\"phone\":\"123\",\"code\":\"123456\",\"agree_terms\":true}",
                "agree_terms | {\"phone\":\"13800000001\",\"code\":\"123456\"}"
            })
    @DisplayName("API-002 参数格式错误 → 40001，不计失败")
    void rejectsMalformedLogin(String field, String body) throws Exception {
        mockMvc.perform(json(post(SMS_LOGIN), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value(field));
        assertThat(rows("acc_login_guard")).isZero();
    }

    // ---- API-006 / 007 / 008 ----

    @Test
    @DisplayName("API-006 退出：会话立即失效，清除会话 Cookie 与游客键；未登录调用也成功")
    void logout() throws Exception {
        Cookie session = loggedIn("13800000001");
        mockMvc.perform(get(ME).cookie(session))
                .andExpect(jsonPath("$.data.is_logged_in").value(true));

        for (int i = 0; i < 2; i++) {
            MockHttpServletResponse response = mockMvc.perform(
                            post(LOGOUT).cookie(session, new Cookie("INK_GUEST", "guest-key")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.logged_out").value(true))
                    .andReturn()
                    .getResponse();
            for (String name : List.of("INK_B_SID", "INK_GUEST")) {
                assertThat(setCookie(response, name)).startsWith(name + "=; Path=/api/v1/buyer; Max-Age=0;");
            }
        }
        assertThat(rows("acc_session")).isZero();
        mockMvc.perform(get(ME).cookie(session))
                .andExpect(jsonPath("$.data.is_logged_in").value(false));
    }

    @Test
    @DisplayName("API-007 游客：is_logged_in=false，buyer 与 session 为 null")
    void meAsGuest() throws Exception {
        mockMvc.perform(get(ME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.is_logged_in").value(false))
                .andExpect(jsonPath("$.data.buyer").isEmpty())
                .andExpect(jsonPath("$.data.session").isEmpty());
    }

    @Test
    @DisplayName("API-008 修改昵称：去首尾空白，扩展区汉字按 1 个字计（2 个字、16 个字）")
    void updatesNickname() throws Exception {
        Cookie session = loggedIn("13800000001");
        Map<String, String> savedByInput =
                Map.of(" 端溪客\\u3000\\n", "端溪客", "𠮷𠮷", "𠮷𠮷", "𠮷".repeat(16), "𠮷".repeat(16));
        for (Map.Entry<String, String> entry : savedByInput.entrySet()) {
            mockMvc.perform(json(patch(PROFILE), nickname(entry.getKey())).cookie(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.nickname").value(entry.getValue()))
                    .andExpect(jsonPath("$.data.phone_masked").value("138****0001"));
            mockMvc.perform(get(ME).cookie(session))
                    .andExpect(jsonPath("$.data.buyer.nickname").value(entry.getValue()));
        }
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
        "砚, LENGTH, 昵称需 2–16 个字",
        "𠮷, LENGTH, 昵称需 2–16 个字",
        "一二三四五六七八九十一二三四五六七, LENGTH, 昵称需 2–16 个字",
        "'   ', LENGTH, 昵称需 2–16 个字",
        "砚\\n友, INVALID, 昵称不能包含换行或控制字符",
        "砚\\u2028友, INVALID, 昵称不能包含换行或控制字符",
        "砚\\u0007友, INVALID, 昵称不能包含换行或控制字符"
    })
    @DisplayName("API-008 昵称不合规 → 40001，昵称不变")
    void rejectsInvalidNickname(String nickname, String code, String message) throws Exception {
        Cookie session = loggedIn("13800000001");
        mockMvc.perform(json(patch(PROFILE), nickname(nickname)).cookie(session))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.errors[0].field").value("nickname"))
                .andExpect(jsonPath("$.errors[0].code").value(code))
                .andExpect(jsonPath("$.errors[0].message").value(message));
        assertThat(jdbc.queryForObject("SELECT nickname FROM acc_buyer", String.class))
                .isEqualTo("砚友0001");
    }

    @Test
    @DisplayName("API-008 需要登录：未登录 40101（先于参数校验），会话过期 40102")
    void profileRequiresLogin() throws Exception {
        assertThat(code(json(patch(PROFILE), nickname("")))).isEqualTo(40101);
        Cookie session = loggedIn("13800000001");
        CLOCK.advance(Duration.ofHours(24));
        assertThat(code(json(patch(PROFILE), nickname("端溪客")).cookie(session))).isEqualTo(40102);
    }

    // ---- 横切 ----

    @Test
    @DisplayName("T-011 DoD 日志（含 DEBUG）不出现验证码、会话令牌、游客键与完整手机号")
    void logsContainNoSecrets() throws Exception {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        // 账号表的 SQL 参数含完整手机号，application-dev.yml 把它设为 INFO，这里与之一致
        Map<Logger, Level> levels = Map.of(
                (Logger) LoggerFactory.getLogger("com.inkstone"), Level.DEBUG,
                (Logger) LoggerFactory.getLogger("org.springframework.web"), Level.DEBUG,
                (Logger) LoggerFactory.getLogger("com.inkstone.account.mapper"), Level.INFO);
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        root.addAppender(logs);
        levels.forEach(Logger::setLevel);
        String code;
        MockHttpServletResponse login;
        try {
            code = sendCode("13800000001");
            assertThat(login("13800000001", wrong(code))).isEqualTo(10003);
            login = mockMvc.perform(json(post(SMS_LOGIN), loginRequest("13800000001", code, true, true)))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse();
            mockMvc.perform(get(ME).cookie(sessionCookie(login))).andExpect(status().isOk());
            mockMvc.perform(post(LOGOUT).cookie(sessionCookie(login))).andExpect(status().isOk());
        } finally {
            levels.keySet().forEach(logger -> logger.setLevel(null));
            root.detachAppender(logs);
        }
        List<String> messages = List.copyOf(logs.list).stream()
                .map(ILoggingEvent::getFormattedMessage)
                .toList();
        // 确认 DEBUG 下确实打印了请求与响应对象
        assertThat(messages)
                .anyMatch(message -> message.contains("SmsLoginRequest[phone=138****0001"))
                .anyMatch(message -> message.contains("SendSmsCodeResponse["));
        for (String secret : List.of(
                code,
                wrong(code),
                "13800000001",
                sessionCookie(login).getValue(),
                login.getCookie("INK_GUEST").getValue())) {
            assertThat(messages).noneMatch(message -> message.contains(secret));
        }
    }

    @Test
    @DisplayName("T-011 DoD Origin 校验接入真实过滤器链：允许来源与无来源通过，其他来源 40301，表单类型 40002，读请求不校验")
    void originCheckedOnRealEndpoints() throws Exception {
        assertThat(code(post(LOGOUT).header("Origin", PUBLIC_BASE_URL))).isZero();
        assertThat(code(post(LOGOUT).header("Referer", PUBLIC_BASE_URL + "/me")))
                .isZero();
        assertThat(code(post(LOGOUT))).isZero();
        assertThat(code(get(ME).header("Origin", "https://evil.example.com"))).isZero();

        Cookie session = loggedIn("13800000001");
        for (String origin : List.of("https://evil.example.com", "null")) {
            mockMvc.perform(post(LOGOUT).cookie(session).header("Origin", origin))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(40301));
        }
        assertThat(code(post(LOGOUT).cookie(session).contentType(MediaType.APPLICATION_FORM_URLENCODED)))
                .isEqualTo(40002);
        mockMvc.perform(get(ME).cookie(session))
                .andExpect(jsonPath("$.data.is_logged_in").value(true));
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
        "/api/v1/buyer;a=b/auth/logout, 40401",
        "/api/v1/%62uyer/auth/logout, 40401",
        "//api/v1/buyer/auth/logout, 40301"
    })
    @DisplayName("T-011 DoD 路径变体不能绕过 Origin 校验：含 ; 或 % 先被拒绝（40401），其余按规范化路径判定")
    void pathVariantsCannotBypassOriginCheck(String path, int expected) throws Exception {
        assertThat(code(post(URI.create("http://localhost" + path)).header("Origin", "https://evil.example.com")))
                .isEqualTo(expected);
    }

    // ---- 工具 ----

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String codeRequest(String phone) {
        return "{\"phone\":\"" + phone + "\",\"purpose\":\"BUYER_LOGIN\"}";
    }

    private static String loginRequest(String phone, String code, boolean agreeTerms, boolean isRemember) {
        return "{\"phone\":\"%s\",\"code\":\"%s\",\"agree_terms\":%s,\"is_remember\":%s}"
                .formatted(phone, code, agreeTerms, isRemember);
    }

    private static String nickname(String nickname) {
        return "{\"nickname\":\"" + nickname + "\"}";
    }

    /** 执行请求，返回响应中的业务码。 */
    private int code(MockHttpServletRequestBuilder request) throws Exception {
        String body = mockMvc.perform(request).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.code");
    }

    private String sendCode(String phone) throws Exception {
        String body = mockMvc.perform(json(post(SMS_CODES), codeRequest(phone)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.data.demo_code");
    }

    /** 再获取一次验证码；恰好与 {@code previous} 相同（百万分之一）时重新获取。 */
    private String sendCodeOtherThan(String phone, String previous) throws Exception {
        String code = sendCode(phone);
        while (code.equals(previous)) {
            CLOCK.advance(Duration.ofSeconds(61));
            code = sendCode(phone);
        }
        return code;
    }

    private int login(String phone, String code) throws Exception {
        return code(json(post(SMS_LOGIN), loginRequest(phone, code, true, false)));
    }

    /** 获取验证码并登录，返回会话 Cookie。 */
    private Cookie loggedIn(String phone, Cookie... requestCookies) throws Exception {
        MockHttpServletRequestBuilder request =
                json(post(SMS_LOGIN), loginRequest(phone, sendCode(phone), true, false));
        if (requestCookies.length > 0) {
            request.cookie(requestCookies);
        }
        return sessionCookie(
                mockMvc.perform(request).andExpect(status().isOk()).andReturn().getResponse());
    }

    /** 与正确验证码不同的 6 位数字。 */
    private static String wrong(String code) {
        return (code.charAt(0) == '9' ? "0" : "9") + code.substring(1);
    }

    private static Cookie sessionCookie(MockHttpServletResponse response) {
        return response.getCookie("INK_B_SID");
    }

    /** 响应中该 Cookie 的最后一条 {@code Set-Cookie}（浏览器以最后一条为准）；没有时为 {@code null}。 */
    private static String setCookie(MockHttpServletResponse response, String name) {
        return response.getHeaders("Set-Cookie").stream()
                .filter(header -> header.startsWith(name + "="))
                .reduce((earlier, later) -> later)
                .orElse(null);
    }

    private int codeRows(String phone) {
        return queryInt("SELECT COUNT(*) FROM acc_sms_code WHERE phone = ?", phone);
    }

    private int buyerRows(String phone) {
        return queryInt("SELECT COUNT(*) FROM acc_buyer WHERE phone = ?", phone);
    }

    private int failCount(String phone) {
        return queryInt("SELECT fail_count FROM acc_login_guard WHERE account_type = 'BUYER' AND login_key = ?", phone);
    }

    private int rows(String table) {
        return queryInt("SELECT COUNT(*) FROM " + table);
    }

    private int queryInt(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }

    /** 同时执行 {@link #THREADS} 次，返回各业务码出现的次数。 */
    private static Map<Integer, Integer> concurrently(Callable<Integer> request) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        Map<Integer, Integer> countByCode = new HashMap<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(THREADS)) {
            List<Future<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                futures.add(pool.submit(() -> {
                    await(start);
                    return request.call();
                }));
            }
            start.countDown();
            for (Future<Integer> future : futures) {
                countByCode.merge(future.get(), 1, Integer::sum);
            }
        }
        return countByCode;
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(30, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** 可替换行为的短信端口；缺省为真实的模拟适配器。 */
    private static final class StubSms implements SmsPort {

        private volatile SmsPort behavior = new MockSmsSender();

        @Override
        public SmsDelivery sendVerifyCode(String phone, String code) {
            return behavior.sendVerifyCode(phone, code);
        }
    }
}
