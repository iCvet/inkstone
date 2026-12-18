package com.inkstone.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.inkstone.common.security.MerchantShopResolver;
import com.inkstone.common.security.ShopAccess;
import com.inkstone.shop.domain.Shop;
import com.inkstone.shop.domain.ShopStatus;
import com.inkstone.shop.mapper.ShopMapper;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** 商家端店铺拦截器的店铺查询（coding-standards 6-15）：实现 {@link MerchantShopResolver}，按商家账号查 {@code shop} 一行，不加锁。 */
@Service
public class ShopAccessResolver implements MerchantShopResolver {

    private final ShopMapper shopMapper;

    public ShopAccessResolver(ShopMapper shopMapper) {
        this.shopMapper = shopMapper;
    }

    @Override
    public Optional<ShopAccess> findByMerchant(long accountId) {
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>()
                .select(Shop::getId, Shop::getName, Shop::getStatus)
                .eq(Shop::getMerchantId, accountId));
        return Optional.ofNullable(shop)
                .map(found -> new ShopAccess(found.getId(), found.getName(), found.getStatus() == ShopStatus.FROZEN));
    }
}
