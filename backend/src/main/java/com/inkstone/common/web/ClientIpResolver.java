package com.inkstone.common.web;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Pattern;

/**
 * 客户端 IP 解析（architecture.md 6.1、api/system.md 第 1 节，PRE-10）。
 *
 * <ol>
 *   <li>仅 test profile：同一请求带有效 {@code X-Test-Support-Token}（等于 {@code INKSTONE_TEST_SUPPORT_TOKEN}，未配置时一律无效）且
 *       {@code X-Test-Client-IP} 是合法 IPv4 / IPv6 字面量时，以它为准（构造多来源 IP）；令牌缺失或不符时忽略该头；
 *   <li>否则取 Nginx 设置的 {@code X-Real-IP}（Nginx 经 {@code real_ip_recursive} 取 cpolar 追加在 {@code X-Forwarded-For} 最右侧
 *       的真实来源，并覆盖客户端自带的同名头）；
 *   <li>没有合法的 {@code X-Real-IP}（dev 直连）时取 TCP 对端地址。
 * </ol>
 *
 * <p>客户端自带的 {@code X-Forwarded-For}、{@code Forwarded} 一律不读，伪造无效。结果为规范化的地址文本（IPv6 为完整形式）。
 */
public class ClientIpResolver {

    public static final String REAL_IP_HEADER = "X-Real-IP";
    public static final String TEST_CLIENT_IP_HEADER = "X-Test-Client-IP";
    public static final String TEST_SUPPORT_TOKEN_HEADER = "X-Test-Support-Token";

    /** 本次请求解析结果的缓存属性名。 */
    static final String ATTRIBUTE = ClientIpResolver.class.getName();

    private static final Pattern IPV4 =
            Pattern.compile("((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)");
    private static final Pattern IPV6_CHARS = Pattern.compile("[0-9A-Fa-f:.]{2,45}");

    private final byte[] testSupportToken;

    /**
     * @param testProfile 是否为 test profile（dev / demo 永远忽略 {@code X-Test-Client-IP}）
     * @param testSupportToken 测试辅助令牌；为空时测试请求头一律无效
     */
    public ClientIpResolver(boolean testProfile, String testSupportToken) {
        this.testSupportToken = testProfile && testSupportToken != null && !testSupportToken.isBlank()
                ? testSupportToken.getBytes(StandardCharsets.UTF_8)
                : null;
    }

    public String resolve(HttpServletRequest request) {
        if (request.getAttribute(ATTRIBUTE) instanceof String cached) {
            return cached;
        }
        String ip = resolveUncached(request);
        request.setAttribute(ATTRIBUTE, ip);
        return ip;
    }

    private String resolveUncached(HttpServletRequest request) {
        if (hasValidTestSupportToken(request)) {
            String testIp = normalize(request.getHeader(TEST_CLIENT_IP_HEADER));
            if (testIp != null) {
                return testIp;
            }
        }
        String realIp = normalize(request.getHeader(REAL_IP_HEADER));
        if (realIp != null) {
            return realIp;
        }
        String remote = normalize(request.getRemoteAddr());
        return remote != null ? remote : request.getRemoteAddr();
    }

    /**
     * 测试辅助令牌判定（api/system.md 第 1 节「令牌判定只有一份」）：test profile、已配置 {@code inkstone.test-support.token} 且请求头
     * {@code X-Test-Support-Token} 与之相等（常量时间比较）。测试辅助拦截器（{@link TestSupportTokenFilter}）、{@code X-Test-Client-IP}
     * 与通用限流豁免都用这一个判定，不另读环境变量。
     */
    public boolean hasValidTestSupportToken(HttpServletRequest request) {
        String token = request.getHeader(TEST_SUPPORT_TOKEN_HEADER);
        return testSupportToken != null
                && token != null
                && MessageDigest.isEqual(testSupportToken, token.getBytes(StandardCharsets.UTF_8));
    }

    /** 合法 IP 字面量返回规范文本，否则 null。只解析字面量，不做 DNS 查询。 */
    static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String candidate = value.strip();
        boolean literal = IPV4.matcher(candidate).matches()
                || (candidate.indexOf(':') >= 0 && IPV6_CHARS.matcher(candidate).matches());
        if (!literal) {
            return null;
        }
        try {
            return InetAddress.getByName(candidate).getHostAddress();
        } catch (UnknownHostException e) {
            return null;
        }
    }
}
