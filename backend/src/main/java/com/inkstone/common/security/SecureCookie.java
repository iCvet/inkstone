package com.inkstone.common.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.util.WebUtils;

/**
 * 身份 Cookie（api.md 1.2 / 1.3）：一律 {@code Secure; HttpOnly; SameSite=Lax}，Path 收窄到本端接口前缀；清除时用相同的 Path。
 *
 * @param name Cookie 名
 * @param path 本端接口前缀
 */
public record SecureCookie(String name, String path) {

    /** 买家会话令牌。 */
    public static final SecureCookie BUYER_SESSION = new SecureCookie("INK_B_SID", "/api/v1/buyer");

    /** 商家（含入驻申请人）会话令牌。 */
    public static final SecureCookie MERCHANT_SESSION = new SecureCookie("INK_M_SID", "/api/v1/merchant");

    /** 运营会话令牌。 */
    public static final SecureCookie OPS_SESSION = new SecureCookie("INK_O_SID", "/api/v1/ops");

    /** 游客键：只用于游客导购会话归属与限流（api/account.md 第 1 节）。 */
    public static final SecureCookie GUEST_KEY = new SecureCookie("INK_GUEST", "/api/v1/buyer");

    /** 请求中的值；缺少或为空时为空。 */
    public Optional<String> read(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, name);
        return cookie == null || cookie.getValue().isEmpty() ? Optional.empty() : Optional.of(cookie.getValue());
    }

    /** 下发会话 Cookie（关闭浏览器即失效）。 */
    public void write(HttpServletResponse response, String value) {
        add(response, builder(value).build());
    }

    /** 下发持久 Cookie。 */
    public void write(HttpServletResponse response, String value, Duration maxAge) {
        add(response, builder(value).maxAge(maxAge).build());
    }

    public void clear(HttpServletResponse response) {
        add(response, builder("").maxAge(Duration.ZERO).build());
    }

    private ResponseCookie.ResponseCookieBuilder builder(String value) {
        return ResponseCookie.from(name, value)
                .path(path)
                .secure(true)
                .httpOnly(true)
                .sameSite("Lax");
    }

    private static void add(HttpServletResponse response, ResponseCookie cookie) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
