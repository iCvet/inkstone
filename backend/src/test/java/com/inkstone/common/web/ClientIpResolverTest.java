package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientIpResolverTest {

    private static final String TOKEN = "test-token";

    private final ClientIpResolver testResolver = new ClientIpResolver(true, TOKEN);

    private static MockHttpServletRequest request(String remote) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(remote);
        return request;
    }

    @Test
    @DisplayName("architecture.md 6.1 只信任 Nginx 的 X-Real-IP；伪造的 X-Forwarded-For / Forwarded 不影响解析结果")
    void trustsOnlyRealIp() {
        MockHttpServletRequest request = request("172.18.0.1");
        request.addHeader(ClientIpResolver.REAL_IP_HEADER, "203.0.113.9");
        request.addHeader("X-Forwarded-For", "1.1.1.1, 2.2.2.2");
        request.addHeader("Forwarded", "for=3.3.3.3");

        assertThat(testResolver.resolve(request)).isEqualTo("203.0.113.9");
    }

    @Test
    @DisplayName("没有合法 X-Real-IP（dev 直连）时取 TCP 对端；X-Forwarded-For 仍被忽略")
    void fallsBackToRemoteAddress() {
        MockHttpServletRequest request = request("127.0.0.1");
        request.addHeader("X-Forwarded-For", "1.1.1.1");
        assertThat(testResolver.resolve(request)).isEqualTo("127.0.0.1");

        MockHttpServletRequest invalid = request("127.0.0.1");
        invalid.addHeader(ClientIpResolver.REAL_IP_HEADER, "evil.example.com");
        assertThat(testResolver.resolve(invalid)).isEqualTo("127.0.0.1");
    }

    @Test
    @DisplayName("api/system.md 第 1 节 test profile + 有效令牌时以 X-Test-Client-IP 为准")
    void usesTestClientIpWithValidToken() {
        MockHttpServletRequest request = request("172.18.0.1");
        request.addHeader(ClientIpResolver.REAL_IP_HEADER, "203.0.113.9");
        request.addHeader(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN);
        request.addHeader(ClientIpResolver.TEST_CLIENT_IP_HEADER, "198.51.100.7");

        assertThat(testResolver.resolve(request)).isEqualTo("198.51.100.7");
    }

    @ParameterizedTest(name = "[{index}] token={0}")
    @CsvSource(
            nullValues = "NONE",
            value = {"NONE", "wrong-token", "''"})
    @DisplayName("api/system.md 第 1 节 不带令牌或令牌不符的 X-Test-Client-IP 被忽略")
    void ignoresTestClientIpWithoutValidToken(String token) {
        MockHttpServletRequest request = request("172.18.0.1");
        request.addHeader(ClientIpResolver.REAL_IP_HEADER, "203.0.113.9");
        request.addHeader(ClientIpResolver.TEST_CLIENT_IP_HEADER, "198.51.100.7");
        if (token != null) {
            request.addHeader(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, token);
        }
        assertThat(testResolver.resolve(request)).isEqualTo("203.0.113.9");
    }

    @Test
    @DisplayName("dev / demo profile 永远忽略 X-Test-Client-IP；test 未配置令牌时也忽略")
    void ignoresTestClientIpOutsideTestOrWithoutConfiguredToken() {
        for (ClientIpResolver resolver :
                new ClientIpResolver[] {new ClientIpResolver(false, TOKEN), new ClientIpResolver(true, "")}) {
            MockHttpServletRequest request = request("172.18.0.1");
            request.addHeader(ClientIpResolver.REAL_IP_HEADER, "203.0.113.9");
            request.addHeader(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN);
            request.addHeader(ClientIpResolver.TEST_CLIENT_IP_HEADER, "198.51.100.7");
            assertThat(resolver.resolve(request)).isEqualTo("203.0.113.9");
        }
    }

    @Test
    @DisplayName("X-Test-Client-IP 不是合法 IP 字面量时忽略该头")
    void ignoresInvalidTestClientIp() {
        MockHttpServletRequest request = request("172.18.0.1");
        request.addHeader(ClientIpResolver.REAL_IP_HEADER, "203.0.113.9");
        request.addHeader(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN);
        request.addHeader(ClientIpResolver.TEST_CLIENT_IP_HEADER, "999.1.1.1");
        assertThat(testResolver.resolve(request)).isEqualTo("203.0.113.9");
    }

    @ParameterizedTest(name = "[{index}] \"{0}\" → {1}")
    @CsvSource(
            nullValues = "NONE",
            value = {
                "203.0.113.9, 203.0.113.9",
                "' 203.0.113.9 ', 203.0.113.9",
                "::1, 0:0:0:0:0:0:0:1",
                "2001:db8::1, 2001:db8:0:0:0:0:0:1",
                "256.1.1.1, NONE",
                "localhost, NONE",
                "deadbeef, NONE",
                "1.2.3, NONE",
                "fe80::1%eth0, NONE",
                "'', NONE"
            })
    @DisplayName("只接受 IPv4 / IPv6 字面量（不做 DNS 查询），IPv6 规范为完整形式")
    void normalizesLiterals(String value, String expected) {
        assertThat(ClientIpResolver.normalize(value)).isEqualTo(expected);
    }

    @Test
    @DisplayName("api/system.md 第 1 节 令牌判定只有一份：test profile + 已配置令牌 + 请求头相等才有效")
    void sharedTokenCheck() {
        MockHttpServletRequest valid = request("127.0.0.1");
        valid.addHeader(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN);
        MockHttpServletRequest wrong = request("127.0.0.1");
        wrong.addHeader(ClientIpResolver.TEST_SUPPORT_TOKEN_HEADER, TOKEN + "x");

        assertThat(testResolver.hasValidTestSupportToken(valid)).isTrue();
        assertThat(testResolver.hasValidTestSupportToken(wrong)).isFalse();
        assertThat(testResolver.hasValidTestSupportToken(request("127.0.0.1"))).isFalse();
        assertThat(new ClientIpResolver(false, TOKEN).hasValidTestSupportToken(valid))
                .isFalse();
        assertThat(new ClientIpResolver(true, " ").hasValidTestSupportToken(valid))
                .isFalse();
    }
}
