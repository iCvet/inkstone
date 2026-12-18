package com.inkstone.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.money.MoneyInput;
import com.inkstone.common.web.ApiResponses;
import com.inkstone.common.web.RequestContext;
import com.inkstone.common.web.WebMvcConfig;
import com.inkstone.support.MutableClock;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 真实的 {@link SecurityConfig} 装配：三端会话拦截器、{@code CurrentUser} 参数与游客键（architecture.md 6.1、api.md 1.3）。 */
@WebMvcTest(controllers = SessionAuthWebMvcTest.SampleController.class)
@TestPropertySource(properties = "inkstone.security.allowed-origins=http://localhost:5173")
@Import({
    ApiResponses.class,
    WebMvcConfig.class,
    SecurityConfig.class,
    SessionAuthWebMvcTest.Config.class,
    SessionAuthWebMvcTest.SampleController.class
})
class SessionAuthWebMvcTest {

    private static final String SECURED = "/api/v1/buyer/sample/secured";
    private static final String GUEST = "/api/v1/buyer/sample/guest";
    private static final String MERCHANT_SECURED = "/api/v1/merchant/sample/secured";
    private static final String OPS_SECURED = "/api/v1/ops/sample/secured";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("没有标注 @GuestAllowed 的接口：未登录、令牌无效 → 40101；会话过期 → 40102；有效 → 注入 CurrentUser")
    void securedEndpoint() throws Exception {
        mockMvc.perform(get(SECURED))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
        mockMvc.perform(get(SECURED).cookie(session("unknown")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
        mockMvc.perform(get(SECURED).cookie(session("expired")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40102));
        mockMvc.perform(get(SECURED).cookie(session("active")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.seen").value("BUYER-7"));
    }

    @Test
    @DisplayName("@GuestAllowed 接口：未登录、会话过期都按游客放行；已登录时拿到身份")
    void guestAllowedEndpoint() throws Exception {
        for (Cookie cookie : new Cookie[] {session(""), session("unknown"), session("expired")}) {
            mockMvc.perform(get(GUEST).cookie(cookie))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.seen").value("guest"));
        }
        mockMvc.perform(get(GUEST).cookie(session("active")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.seen").value("7"));
    }

    @Test
    @DisplayName("T-011 DoD 未登录 + 非法金额查询参数 → 40101（不是 40001）；登录后才报 40001")
    void authenticationBeforeMoneyInput() throws Exception {
        mockMvc.perform(get("/api/v1/buyer/sample/money").param("min_price", "1e3"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
        mockMvc.perform(get("/api/v1/buyer/sample/money")
                        .param("min_price", "1e3")
                        .cookie(session("active")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
    }

    @Test
    @DisplayName("接口声明了 CurrentUser 却误标 @GuestAllowed：游客得到 40101，不会以 null 身份执行")
    void currentUserNeverNull() throws Exception {
        mockMvc.perform(get("/api/v1/buyer/sample/mislabelled"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
    }

    @Test
    @DisplayName("买家端不存在的接口：未登录也返回 40401；非买家端路径不受买家会话拦截")
    void unknownAndOtherPaths() throws Exception {
        mockMvc.perform(get("/api/v1/buyer/sample/none"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401));
        mockMvc.perform(get("/api/v1/common/sample"))
                .andExpect(status().isOk())
                .andExpect(cookie().doesNotExist("INK_GUEST"));
    }

    @Test
    @DisplayName("日志上下文：登录后处理请求期间有 account_id，请求结束即移除")
    void accountIdInMdcDuringRequestOnly() throws Exception {
        mockMvc.perform(get("/api/v1/buyer/sample/mdc").cookie(session("active")))
                .andExpect(jsonPath("$.data.seen").value("7"));
        assertThat(MDC.get(RequestContext.MDC_ACCOUNT_ID)).isNull();
    }

    @Test
    @DisplayName("游客键：买家端请求没有 INK_GUEST 时下发随机会话 Cookie；已有时不重发")
    void issuesGuestKeyOnce() throws Exception {
        String first = mockMvc.perform(get(GUEST))
                .andExpect(header().string("Set-Cookie", containsString("INK_GUEST=")))
                .andExpect(header().string("Set-Cookie", containsString("Path=/api/v1/buyer")))
                .andExpect(header().string("Set-Cookie", containsString("Secure")))
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=Lax")))
                .andExpect(header().string("Set-Cookie", not(containsString("Max-Age"))))
                .andReturn()
                .getResponse()
                .getCookie("INK_GUEST")
                .getValue();
        mockMvc.perform(get(GUEST)).andExpect(cookie().value("INK_GUEST", not(first)));
        mockMvc.perform(get(GUEST).cookie(new Cookie("INK_GUEST", first)))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    @DisplayName("REQ-002 规则 2 三端分 Cookie、分路径前缀：本端 Cookie 才认；他端 Cookie（即使令牌有效）→ 40101")
    void clientsUseOwnCookie() throws Exception {
        mockMvc.perform(get(MERCHANT_SECURED).cookie(new Cookie("INK_M_SID", "active")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.seen").value("MERCHANT-7"));
        mockMvc.perform(get(OPS_SECURED).cookie(new Cookie("INK_O_SID", "active")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.seen").value("OPS-7"));
        for (Cookie other : new Cookie[] {session("active"), new Cookie("INK_O_SID", "active")}) {
            mockMvc.perform(get(MERCHANT_SECURED).cookie(other))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(40101));
        }
        mockMvc.perform(get(OPS_SECURED).cookie(new Cookie("INK_M_SID", "active")))
                .andExpect(jsonPath("$.code").value(40101));
        mockMvc.perform(get(MERCHANT_SECURED).cookie(new Cookie("INK_M_SID", "expired")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40102));
        mockMvc.perform(get(MERCHANT_SECURED)).andExpect(cookie().doesNotExist("INK_GUEST"));
    }

    @Test
    @DisplayName("REQ-002-AC3 商家 / 运营端带 X-Background-Request: 1 不刷新活跃时刻，其他值照常刷新；买家端一律刷新")
    void backgroundRequestsDoNotRefreshOnAdminClients() throws Exception {
        Config.REFRESHES.clear();
        mockMvc.perform(
                get(MERCHANT_SECURED).cookie(new Cookie("INK_M_SID", "active")).header("X-Background-Request", "1"));
        mockMvc.perform(
                get(OPS_SECURED).cookie(new Cookie("INK_O_SID", "active")).header("X-Background-Request", "1"));
        mockMvc.perform(
                get(MERCHANT_SECURED).cookie(new Cookie("INK_M_SID", "active")).header("X-Background-Request", "0"));
        mockMvc.perform(get(MERCHANT_SECURED).cookie(new Cookie("INK_M_SID", "active")));
        mockMvc.perform(get(SECURED).cookie(session("active")).header("X-Background-Request", "1"));
        assertThat(Config.REFRESHES)
                .containsExactly("MERCHANT:false", "OPS:false", "MERCHANT:true", "MERCHANT:true", "BUYER:true");
    }

    private static Cookie session(String token) {
        return new Cookie("INK_B_SID", token);
    }

    @RestController
    static class SampleController {

        /** 字符串返回值不经统一响应包装，用对象返回。 */
        record Sample(String seen) {}

        @GetMapping({SECURED, MERCHANT_SECURED, OPS_SECURED})
        Sample secured(CurrentUser user) {
            return new Sample(user.accountType() + "-" + user.accountId());
        }

        @GuestAllowed
        @GetMapping(GUEST)
        Sample guest(Optional<CurrentUser> user) {
            return new Sample(user.map(u -> String.valueOf(u.accountId())).orElse("guest"));
        }

        @GuestAllowed
        @GetMapping("/api/v1/buyer/sample/mislabelled")
        long mislabelled(CurrentUser user) {
            return user.accountId();
        }

        @GetMapping("/api/v1/buyer/sample/money")
        BigDecimal money(@MoneyInput @RequestParam("min_price") BigDecimal minPrice) {
            return minPrice;
        }

        @GetMapping("/api/v1/buyer/sample/mdc")
        Sample mdc() {
            return new Sample(MDC.get(RequestContext.MDC_ACCOUNT_ID));
        }

        @GetMapping("/api/v1/common/sample")
        Sample common() {
            return new Sample("ok");
        }
    }

    @TestConfiguration
    static class Config {

        @Bean
        Clock clock() {
            return MutableClock.at("2026-11-21T14:35:12");
        }

        /** 各次查询的「账号类型:是否刷新活跃时刻」。 */
        static final List<String> REFRESHES = new CopyOnWriteArrayList<>();

        /** 会话查询替身：各端都认识 active、expired 两个令牌（端之间的隔离由各端只读本端 Cookie 保证）。 */
        @Bean
        SessionResolver sessionResolver() {
            return (accountType, digest, refreshActivity) -> {
                REFRESHES.add(accountType + ":" + refreshActivity);
                if (digest.equals(SecureTokens.digest("active"))) {
                    return new SessionLookup.Active(new CurrentUser(accountType, 7, digest));
                }
                return digest.equals(SecureTokens.digest("expired"))
                        ? new SessionLookup.Expired()
                        : new SessionLookup.NotFound();
            };
        }
    }
}
