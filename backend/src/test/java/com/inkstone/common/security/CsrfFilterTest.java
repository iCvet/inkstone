package com.inkstone.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.web.ApiResponses;
import com.inkstone.support.MutableClock;
import com.jayway.jsonpath.JsonPath;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/** 写操作的 {@code Origin} 与 {@code Content-Type} 校验（api.md 1.3「CSRF」、architecture.md 6.1、coding-standards 7.1）。 */
class CsrfFilterTest {

    private static final String ALLOWED = "http://localhost:5173";
    private static final String BUYER_WRITE = "/api/v1/buyer/auth/logout";

    private final CsrfFilter filter = new CsrfFilter(
            Set.of("buyer"),
            Set.of(ALLOWED, "https://demo.example.com"),
            new ApiResponses(MutableClock.at("2026-11-21T14:35:12")),
            JsonMapper.builder().build());

    private final Logger logger = (Logger) LoggerFactory.getLogger(CsrfFilter.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void captureLogs() {
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void releaseLogs() {
        logger.detachAppender(logs);
    }

    @ParameterizedTest(name = "Origin: {0}")
    @ValueSource(
            strings = {ALLOWED, "https://demo.example.com", "https://demo.example.com:443", "HTTPS://Demo.Example.com"})
    @DisplayName("允许的来源：通过")
    void allowsListedOrigin(String origin) throws Exception {
        MockHttpServletRequest request = request("POST", BUYER_WRITE);
        request.addHeader("Origin", origin);
        assertPassed(request);
        assertThat(logs.list).isEmpty();
    }

    @ParameterizedTest(name = "Origin: {0}")
    @ValueSource(
            strings = {
                "null",
                "",
                "https://evil.example.com",
                "http://localhost",
                "http://localhost:5174",
                "https://localhost:5173",
                "http://localhost:5173.evil.example.com",
                "https://demo.example.com.evil.com",
                "https://sub.demo.example.com",
                "not a url"
            })
    @DisplayName("不在允许清单（协议、主机、端口任一不同）或 Origin: null → 40301")
    void rejectsOtherOrigin(String origin) throws Exception {
        MockHttpServletRequest request = request("POST", BUYER_WRITE);
        request.addHeader("Origin", origin);
        // 有 Origin 时以它为准，不看 Referer
        request.addHeader("Referer", ALLOWED + "/login");
        assertRejected(request, 403, 40301);
    }

    @Test
    @DisplayName("没有 Origin 时按 Referer 的来源判定；二者都没有时放行")
    void fallsBackToReferer() throws Exception {
        MockHttpServletRequest allowed = request("POST", BUYER_WRITE);
        allowed.addHeader("Referer", ALLOWED + "/me?tab=1");
        assertPassed(allowed);

        MockHttpServletRequest rejected = request("POST", BUYER_WRITE);
        rejected.addHeader("Referer", "https://evil.example.com/" + ALLOWED);
        assertRejected(rejected, 403, 40301);

        assertPassed(request("POST", BUYER_WRITE));
    }

    @ParameterizedTest(name = "Referer: {0}")
    @ValueSource(
            strings = {
                ALLOWED,
                ALLOWED + "/search?kw=a|b{c}^`\"<>",
                ALLOWED + "?kw={x}",
                ALLOWED + "/guide#a|b?c",
                ALLOWED + "/login?return=https://evil.example.com/",
                ALLOWED + "?@evil.example.com/"
            })
    @DisplayName("Referer 的查询串与片段不影响来源判定：含浏览器不转义的字符时同源请求照常通过")
    void ignoresRefererQueryAndFragment(String referer) throws Exception {
        MockHttpServletRequest request = request("POST", BUYER_WRITE);
        request.addHeader("Referer", referer);
        assertPassed(request);
    }

    @ParameterizedTest(name = "Referer: {0}")
    @ValueSource(
            strings = {
                ALLOWED + "@evil.example/",
                ALLOWED + "@evil.example?a|b",
                ALLOWED + ".evil.example/",
                ALLOWED + "0/",
                "http://localhost/",
                "http://localhost.evil.example:5173/",
                "https://demo.example.com.evil.example/?a|b",
                "https://demo.example.com%2F@evil.example/",
                "https://demo.example.com\\@evil.example/",
                "https://evil.example/" + ALLOWED,
                "https://evil.example/?" + ALLOWED,
                "https://evil.example?r=" + ALLOWED + "/|",
                "https://evil.example#" + ALLOWED,
                "https://evil.example/?a#" + ALLOWED,
                "?" + ALLOWED,
                "#" + ALLOWED,
                "//localhost:5173/",
                "null",
                ""
            })
    @DisplayName("Referer 伪装成允许的来源（用户信息、前缀、路径、查询串、片段中出现允许的来源）→ 40301")
    void rejectsDisguisedReferer(String referer) throws Exception {
        MockHttpServletRequest request = request("POST", BUYER_WRITE);
        request.addHeader("Referer", referer);
        assertRejected(request, 403, 40301);
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
    @DisplayName("全部写方法都校验")
    void checksEveryWriteMethod(String method) throws Exception {
        assertRejected(crossSite(method, BUYER_WRITE), 403, 40301);
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "HEAD", "OPTIONS"})
    @DisplayName("读方法不校验")
    void skipsReadMethods(String method) throws Exception {
        assertPassed(crossSite(method, "/api/v1/buyer/account/me"));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/callbacks/payments/alipay-sandbox",
                "/api/v1/test-support/reset",
                "/api/v1/buyers/x",
                "/api/v1",
                "/buyer/api/v1/x"
            })
    @DisplayName("支付回调、测试辅助与不属于校验范围的路径不校验")
    void skipsOtherPaths(String uri) throws Exception {
        assertPassed(crossSite("POST", uri));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/buyer;a=b/auth/logout",
                "/api/v1;x/buyer/auth/logout",
                "/api/v1/%62uyer/auth/logout",
                "//api/v1/buyer/auth/logout",
                "/api//v1/./buyer/auth/logout",
                "/api/v1/callbacks/../buyer/auth/logout"
            })
    @DisplayName("coding-standards 7.1 路径变体按规范化路径判定，不能绕过校验")
    void checksPathVariants(String uri) throws Exception {
        assertRejected(crossSite("POST", uri), 403, 40301);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
        "application/json, true",
        "application/json;charset=UTF-8, true",
        "multipart/form-data;boundary=x, true",
        "text/plain, false",
        "application/x-www-form-urlencoded, false",
        "application/*, false",
        "garbage, false"
    })
    @DisplayName("写操作只接受 application/json 与 multipart/form-data，其他 40002")
    void restrictsContentType(String contentType, boolean accepted) throws Exception {
        MockHttpServletRequest request = request("POST", BUYER_WRITE);
        request.setContentType(contentType);
        if (accepted) {
            assertPassed(request);
        } else {
            assertRejected(request, 400, 40002);
        }
    }

    @Test
    @DisplayName("拒绝时记 WARN：含 Origin 与路径，不含 Cookie；Referer 只记来源，不记路径与查询串")
    void logsRejectionWithoutCookies() throws Exception {
        MockHttpServletRequest byOrigin = crossSite("POST", BUYER_WRITE);
        byOrigin.addHeader("Cookie", "INK_B_SID=secret-token");
        assertRejected(byOrigin, 403, 40301);
        assertThat(logs.list).singleElement().satisfies(event -> {
            assertThat(event.getLevel()).isEqualTo(Level.WARN);
            assertThat(event.getFormattedMessage())
                    .contains("https://evil.example.com", "POST", BUYER_WRITE)
                    .doesNotContain("secret-token");
        });

        logs.list.clear();
        MockHttpServletRequest byReferer = request("POST", BUYER_WRITE);
        byReferer.addHeader("Referer", "https://evil.example.com/page?token=abc");
        assertRejected(byReferer, 403, 40301);
        assertThat(logs.list)
                .singleElement()
                .extracting(ILoggingEvent::getFormattedMessage)
                .asString()
                .contains("https://evil.example.com,")
                .doesNotContain("token=abc");
    }

    private static MockHttpServletRequest request(String method, String uri) {
        return new MockHttpServletRequest(method, uri);
    }

    private static MockHttpServletRequest crossSite(String method, String uri) {
        MockHttpServletRequest request = request(method, uri);
        request.addHeader("Origin", "https://evil.example.com");
        return request;
    }

    private void assertPassed(MockHttpServletRequest request) throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        assertThat(chain.getRequest()).isNotNull();
    }

    private void assertRejected(MockHttpServletRequest request, int status, int code) throws Exception {
        MockFilterChain chain = new MockFilterChain();
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, chain);
        assertThat(chain.getRequest()).isNull();
        assertThat(response.getStatus()).isEqualTo(status);
        assertThat((Integer) JsonPath.read(response.getContentAsString(), "$.code"))
                .isEqualTo(code);
    }
}
