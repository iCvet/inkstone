/**
 * 三端会话拦截器、@GuestAllowed 等注解、当前身份；会话经 SessionResolver 端口查询（TL-A13）。商家端店铺拦截器（@RequiresShop、
 * ShopAccess），店铺经 MerchantShopResolver 端口查询（coding-standards 6-15）。
 */
package com.inkstone.common.security;
