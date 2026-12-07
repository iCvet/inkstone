package com.inkstone.common.web;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.FieldErrorItem;
import com.inkstone.common.money.MoneyInput;
import com.inkstone.common.money.MoneyInputs;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 查询参数上的 {@code @MoneyInput}（api.md 1.7、coding-standards 6-8）：在参数绑定前按原始字符串校验，不符合时 40001
 * （{@code field} 为参数名，{@code code=INVALID}）。
 *
 * <p>不用转换器 / 格式化器：Spring 的 TypeConverterDelegate 在转换服务失败后会退回默认的 {@code CustomNumberEditor}
 * 并吞掉失败（{@code "1e3"} 变成 1000，空串变成 null），无法按规则拒绝。校验通过的值再由默认绑定转为 BigDecimal。
 *
 * <p>只识别显式 {@code @RequestParam("名") @MoneyInput BigDecimal} 参数；不支持 {@code @ModelAttribute} 查询对象与省略
 * {@code @RequestParam} 的写法（ArchUnit 规则约束，coding-standards 6-8）。执行顺序为 {@link InterceptorOrders#MONEY_INPUT_QUERY}，
 * 在鉴权之后：未登录请求带非法金额得 40101。
 */
public class MoneyInputQueryInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        for (MethodParameter parameter : handlerMethod.getMethodParameters()) {
            RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
            if (requestParam == null || !parameter.hasParameterAnnotation(MoneyInput.class)) {
                continue;
            }
            String name = requestParam.name().isEmpty() ? parameter.getParameterName() : requestParam.name();
            String[] values = request.getParameterValues(name);
            if (values == null) {
                continue;
            }
            for (String value : values) {
                if (!MoneyInputs.PATTERN.matcher(value).matches()) {
                    throw BizException.invalidField(name, FieldErrorItem.INVALID, FieldErrorItem.MESSAGE_INVALID);
                }
            }
        }
        return true;
    }
}
