package com.inkstone.common.web;

/**
 * Spring MVC 拦截器的执行顺序（coding-standards 6-8、api.md 1.9「认证与端 → 参数格式」）：注册拦截器时必须用这里的常量
 * {@code .order(...)}，数值小的先执行。servlet 过滤器（RequestIdFilter、通用 IP 限流、Origin 校验）早于全部拦截器，不受此约束。
 */
public final class InterceptorOrders {

    /** 鉴权与端（common/security，T-011 注册）：未登录先返回 40101。 */
    public static final int AUTH = 100;

    /**
     * 商家端店铺拦截器（common/security 的 {@code MerchantShopInterceptor}，coding-standards 6-15）：认证之后、查询参数与请求体解析之前判定
     * 40302 / 40303。
     */
    public static final int MERCHANT_SHOP = 150;

    /** 查询参数金额校验（{@link MoneyInputQueryInterceptor}）：必须在鉴权之后。 */
    public static final int MONEY_INPUT_QUERY = 200;

    private InterceptorOrders() {}
}
