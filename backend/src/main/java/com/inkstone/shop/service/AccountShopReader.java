package com.inkstone.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.inkstone.account.port.MerchantShop;
import com.inkstone.account.port.MerchantShopReader;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.shop.domain.Shop;
import com.inkstone.shop.mapper.ShopMapper;
import com.inkstone.system.dto.FileRef;
import com.inkstone.system.service.FileRefService;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** 为 account 的当前商家身份（API-019 / 021）提供店铺字段：实现 {@link MerchantShopReader}。 */
@Service
public class AccountShopReader implements MerchantShopReader {

    private final ShopMapper shopMapper;
    private final FileRefService fileRefService;

    public AccountShopReader(ShopMapper shopMapper, FileRefService fileRefService) {
        this.shopMapper = shopMapper;
        this.fileRefService = fileRefService;
    }

    @Override
    public Optional<MerchantShop> findByMerchant(CurrentUser merchant) {
        if (merchant.accountType() != OperatorType.MERCHANT) {
            throw new IllegalArgumentException("not a merchant: " + merchant.accountType());
        }
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getMerchantId, merchant.accountId()));
        if (shop == null) {
            return Optional.empty();
        }
        return Optional.of(new MerchantShop(
                shop.getId(),
                shop.getName(),
                logoUrl(shop, merchant),
                shop.getStatus().name(),
                shop.getCsHours(),
                shop.getFrozenReason(),
                shop.getFrozenAt()));
    }

    private String logoUrl(Shop shop, CurrentUser viewer) {
        Long logoFileId = shop.getLogoFileId();
        if (logoFileId == null) {
            return null;
        }
        FileRef ref = fileRefService.findAll(List.of(logoFileId), viewer).get(logoFileId);
        return ref == null ? null : ref.url();
    }
}
