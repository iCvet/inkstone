package com.inkstone.common.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inkstone.common.web.ApiResponses;
import com.inkstone.common.web.WebMvcConfig;
import com.inkstone.support.MutableClock;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商家 / 运营写接口的 {@code Origin} 校验，按 dev 的真实允许清单（application-dev.yml）：商家后台 {@code localhost:5174}、运营后台
 * {@code localhost:5175} 等开发服务器通过，其他来源 40301（api.md 1.3、architecture.md 6.1，T-012 DoD）。
 */
@WebMvcTest(controllers = AdminOriginWebMvcTest.SampleController.class)
@ActiveProfiles("dev")
@Import({
    ApiResponses.class,
    WebMvcConfig.class,
    SecurityConfig.class,
    AdminOriginWebMvcTest.Config.class,
    AdminOriginWebMvcTest.SampleController.class
})
class AdminOriginWebMvcTest {

    private static final String MERCHANT_LOGIN = "/api/v1/merchant/auth/login";
    private static final String MERCHANT_WRITE = "/api/v1/merchant/sample/write";
    private static final String OPS_LOGIN = "/api/v1/ops/auth/login";
    private static final String OPS_WRITE = "/api/v1/ops/sample/write";

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest(name = "{0} ← {1}")
    @CsvSource({
        MERCHANT_LOGIN + ", http://localhost:5174",
        MERCHANT_WRITE + ", http://localhost:5174",
        MERCHANT_LOGIN + ", http://127.0.0.1:5174",
        OPS_LOGIN + ", http://localhost:5175",
        OPS_WRITE + ", http://localhost:5175",
        OPS_LOGIN + ", http://127.0.0.1:5175"
    })
    @DisplayName("T-012 DoD dev 下来自商家 / 运营开发服务器的写请求通过")
    void allowsDevServers(String path, String origin) throws Exception {
        mockMvc.perform(post(path).cookie(sessions()).header("Origin", origin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(
            strings = {
                MERCHANT_LOGIN,
                MERCHANT_WRITE,
                OPS_LOGIN,
                OPS_WRITE,
                "/api/v1//merchant/auth/login",
                "/api/v1/./merchant/auth/login",
                "/api//v1/ops/auth/login",
                "/api/v1/x/../ops/auth/login"
            })
    @DisplayName("非允许来源（含路径变体）→ 40301，不进入接口")
    void rejectsOtherOrigins(String path) throws Exception {
        for (String origin : new String[] {"https://evil.example.com", "http://localhost:5176", "null"}) {
            mockMvc.perform(post(path).cookie(sessions()).header("Origin", origin))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(40301));
        }
    }

    private static Cookie[] sessions() {
        return new Cookie[] {new Cookie("INK_M_SID", "active"), new Cookie("INK_O_SID", "active")};
    }

    @RestController
    static class SampleController {

        record Done(boolean done) {}

        @GuestAllowed
        @PostMapping({MERCHANT_LOGIN, OPS_LOGIN})
        Done login() {
            return new Done(true);
        }

        @PostMapping({MERCHANT_WRITE, OPS_WRITE})
        Done write(CurrentUser user) {
            return new Done(true);
        }
    }

    @TestConfiguration
    static class Config {

        @Bean
        Clock clock() {
            return MutableClock.at("2026-12-18T10:00:00");
        }

        @Bean
        SessionResolver sessionResolver() {
            return (accountType, digest, refreshActivity) -> digest.equals(SecureTokens.digest("active"))
                    ? new SessionLookup.Active(new CurrentUser(accountType, 7, digest))
                    : new SessionLookup.NotFound();
        }
    }
}
