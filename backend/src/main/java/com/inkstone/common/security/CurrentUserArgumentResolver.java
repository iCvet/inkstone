package com.inkstone.common.security;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import java.util.Optional;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * 把 {@link SessionAuthInterceptor} 确认的身份注入 controller 参数：{@code CurrentUser}（没有登录身份时 40101，不会得到 null）或
 * {@code Optional<CurrentUser>}（游客可用的接口）。
 */
public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    static final String ATTRIBUTE = CurrentUser.class.getName();

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.nestedIfOptional().getNestedParameterType() == CurrentUser.class;
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        Object user = webRequest.getAttribute(ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        if (parameter.getParameterType() == Optional.class) {
            return Optional.ofNullable(user);
        }
        if (user == null) {
            throw BizException.of(ErrorCode.UNAUTHENTICATED);
        }
        return user;
    }
}
