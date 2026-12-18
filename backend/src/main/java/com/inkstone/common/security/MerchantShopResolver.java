package com.inkstone.common.security;

import java.util.Optional;

/**
 * 商家店铺查询端口（architecture.md 3.2，coding-standards 6-15）：{@link MerchantShopInterceptor} 经它按商家账号查店铺，由 shop 实现，common 不
 * 依赖 shop。只读、只服务当前请求（按单个账号查询）。
 */
public interface MerchantShopResolver {

    /**
     * @param accountId 商家账号 ID（{@code acc_merchant.id}）
     * @return 该账号的店铺；还没有店铺（入驻申请人，database.md 4.2）时为空
     */
    Optional<ShopAccess> findByMerchant(long accountId);
}
