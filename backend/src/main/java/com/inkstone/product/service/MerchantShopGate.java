package com.inkstone.product.service;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.shop.dto.OwnShop;
import com.inkstone.shop.service.ShopQueryService;
import org.springframework.stereotype.Component;

/**
 * 商家端商品接口的身份前提（api/product.md 1 节）：全部数据按「当前商家的店铺」过滤；还没有店铺的入驻申请人 → 40302；店铺已冻结时写接口
 * → 40303（列表与详情照常）。
 */
@Component
class MerchantShopGate {

    private final ShopQueryService shopQueryService;

    MerchantShopGate(ShopQueryService shopQueryService) {
        this.shopQueryService = shopQueryService;
    }

    /** 读接口：当前商家的店铺。 */
    OwnShop requireShop(CurrentUser merchant) {
        return shopQueryService
                .findOwnShop(merchant.accountId())
                .orElseThrow(() -> BizException.of(ErrorCode.MERCHANT_NOT_APPROVED));
    }

    /** 写接口（冻结受限）：店铺须为营业中。 */
    OwnShop requireWritableShop(CurrentUser merchant) {
        OwnShop shop = requireShop(merchant);
        if (shop.isFrozen()) {
            throw BizException.of(ErrorCode.SHOP_FROZEN);
        }
        return shop;
    }
}
