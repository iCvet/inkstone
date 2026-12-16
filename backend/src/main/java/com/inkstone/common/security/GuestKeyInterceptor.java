package com.inkstone.common.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/** 买家端请求缺少 {@code INK_GUEST} 时下发新的游客键（会话 Cookie，api/account.md 第 1 节）。 */
public class GuestKeyInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (handler instanceof HandlerMethod
                && SecureCookie.GUEST_KEY.read(request).isEmpty()) {
            SecureCookie.GUEST_KEY.write(response, SecureTokens.generate());
        }
        return true;
    }
}
