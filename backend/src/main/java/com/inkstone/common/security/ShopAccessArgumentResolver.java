package com.inkstone.common.security;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * 把 {@link MerchantShopInterceptor} 确认的店铺注入 controller 的 {@link ShopAccess} 参数。取不到时说明处理方法漏标 {@link RequiresShop}（或不在
 * 商家端前缀下），属于程序错误，抛 {@link IllegalStateException}，在测试中即暴露。
 */
public class ShopAccessArgumentResolver implements HandlerMethodArgumentResolver {

    static final String ATTRIBUTE = ShopAccess.class.getName();

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType() == ShopAccess.class;
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        Object shop = webRequest.getAttribute(ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        if (shop == null) {
            throw new IllegalStateException("ShopAccess is not resolved; annotate the handler with @RequiresShop: "
                    + parameter.getExecutable());
        }
        return shop;
    }
}
