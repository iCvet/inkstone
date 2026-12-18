package com.inkstone.common.security;

import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 商家端店铺拦截器（coding-standards 6-15，api.md 1.9 第 1 步）：只处理标注了 {@link RequiresShop} 的处理方法，在认证之后、请求体与参数解析之前
 * 判定——没有店铺 → 40302；写接口且店铺已冻结 → 40303；通过时把 {@link ShopAccess} 放入请求，供 {@link ShopAccessArgumentResolver} 注入。
 * 以 {@link com.inkstone.common.web.InterceptorOrders#MERCHANT_SHOP} 注册在商家端接口前缀上。
 *
 * <p>读店铺不在业务事务内；与运营冻结并发时以这里读到的状态为准（店铺不在全局加锁顺序中）。
 */
public class MerchantShopInterceptor implements HandlerInterceptor {

    private final MerchantShopResolver resolver;

    public MerchantShopInterceptor(MerchantShopResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        RequiresShop requirement = requirementOf(method);
        if (requirement == null) {
            return true;
        }
        if (!(request.getAttribute(CurrentUserArgumentResolver.ATTRIBUTE) instanceof CurrentUser user)
                || user.accountType() != OperatorType.MERCHANT) {
            throw new IllegalStateException("@RequiresShop needs an authenticated merchant: " + method);
        }
        ShopAccess shop = resolver.findByMerchant(user.accountId())
                .orElseThrow(() -> BizException.of(ErrorCode.MERCHANT_NOT_APPROVED));
        if (requirement.writable() && shop.frozen()) {
            throw BizException.of(ErrorCode.SHOP_FROZEN);
        }
        request.setAttribute(ShopAccessArgumentResolver.ATTRIBUTE, shop);
        return true;
    }

    /** 方法上的注解覆盖类上的注解。 */
    private static RequiresShop requirementOf(HandlerMethod method) {
        RequiresShop onMethod = AnnotatedElementUtils.findMergedAnnotation(method.getMethod(), RequiresShop.class);
        return onMethod != null
                ? onMethod
                : AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), RequiresShop.class);
    }
}
