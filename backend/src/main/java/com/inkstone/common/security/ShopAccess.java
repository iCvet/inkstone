package com.inkstone.common.security;

/**
 * 当前商家的店铺（coding-standards 6-15）：由 {@link MerchantShopInterceptor} 经 {@link MerchantShopResolver} 查出，controller 以参数接收后传给
 * service，service 不再自行查询当前商家的店铺。
 *
 * @param shopId 店铺 ID，商家端数据一律按它过滤
 * @param shopName 店铺名：商家操作日志的操作人展示名（{@code Operator.merchant}，ux-spec 6.17）
 * @param frozen 店铺是否已冻结（读接口照常可查，页面按它置灰写操作）
 */
public record ShopAccess(long shopId, String shopName, boolean frozen) {}
