package com.inkstone.account.port;

import com.inkstone.common.security.CurrentUser;
import java.util.Optional;

/**
 * 商家账号的店铺只读端口：account 在 shop 之下、不能直接读店铺，当前商家身份（API-019 / 021）需要的店铺字段由 shop 模块实现本接口提供。
 * 只读、不改状态。
 */
public interface MerchantShopReader {

    /**
     * 查询该商家账号经营的店铺（一个账号至多一家，database.md {@code uk_shop_merchant_id}）。
     *
     * @param merchant 当前商家（同时作为 Logo 地址的查看者）
     * @return 尚未开通店铺（申请人）时为空
     */
    Optional<MerchantShop> findByMerchant(CurrentUser merchant);
}
