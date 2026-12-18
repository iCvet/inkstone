package com.inkstone.shop.dto;

import com.inkstone.shop.domain.ShopStatus;

/** 当前商家自己的店铺（商家端各模块按「当前商家的店铺」过滤数据、判断冻结受限，api.md 1.2）。 */
public record OwnShop(Long shopId, String shopName, ShopStatus status) {

    public boolean isFrozen() {
        return status == ShopStatus.FROZEN;
    }
}
