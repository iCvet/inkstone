package com.inkstone.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.inkstone.shop.domain.Shop;
import com.inkstone.shop.dto.OwnShop;
import com.inkstone.shop.mapper.ShopMapper;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** 店铺查询，供上层模块调用。 */
@Service
public class ShopQueryService {

    private final ShopMapper shopMapper;

    public ShopQueryService(ShopMapper shopMapper) {
        this.shopMapper = shopMapper;
    }

    /** 商家账号的店铺（一个商家账号至多一家）；入驻尚未通过、还没有店铺时为空。不加锁。 */
    public Optional<OwnShop> findOwnShop(long merchantId) {
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getMerchantId, merchantId));
        return Optional.ofNullable(shop).map(found -> new OwnShop(found.getId(), found.getName(), found.getStatus()));
    }
}
