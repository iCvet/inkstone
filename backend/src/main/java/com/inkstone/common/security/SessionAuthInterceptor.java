package com.inkstone.common.security;

import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.web.RequestContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

/**
 * 一端的登录校验（architecture.md 6.1、api.md 1.3）：从本端 Cookie 取令牌，经 {@link SessionResolver} 按摘要查会话；有效时把
 * {@link CurrentUser} 放进请求、账号 ID 写入日志上下文。未登录 40101、已过期 40102；{@link GuestAllowed} 接口两种情况都按游客放行。
 *
 * <p>每端一个实例，以 {@link com.inkstone.common.web.InterceptorOrders#AUTH} 注册在该端的接口前缀上。
 */
public class SessionAuthInterceptor implements HandlerInterceptor {

    private final OperatorType accountType;
    private final SecureCookie sessionCookie;
    private final SessionResolver sessionResolver;

    public SessionAuthInterceptor(
            OperatorType accountType, SecureCookie sessionCookie, SessionResolver sessionResolver) {
        this.accountType = accountType;
        this.sessionCookie = sessionCookie;
        this.sessionResolver = sessionResolver;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (handler instanceof ResourceHttpRequestHandler) {
            // 不存在的接口落到静态资源处理器：照常返回 40401，不因未登录变成 40101
            return true;
        }
        SessionLookup lookup = sessionCookie
                .read(request)
                .map(token -> sessionResolver.resolve(accountType, SecureTokens.digest(token)))
                .orElseGet(SessionLookup.NotFound::new);
        if (lookup instanceof SessionLookup.Active active) {
            request.setAttribute(CurrentUserArgumentResolver.ATTRIBUTE, active.user());
            MDC.put(RequestContext.MDC_ACCOUNT_ID, String.valueOf(active.user().accountId()));
            return true;
        }
        if (isGuestAllowed(handler)) {
            return true;
        }
        throw BizException.of(
                lookup instanceof SessionLookup.Expired ? ErrorCode.SESSION_EXPIRED : ErrorCode.UNAUTHENTICATED);
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        MDC.remove(RequestContext.MDC_ACCOUNT_ID);
    }

    private static boolean isGuestAllowed(Object handler) {
        return handler instanceof HandlerMethod method && method.hasMethodAnnotation(GuestAllowed.class);
    }
}
