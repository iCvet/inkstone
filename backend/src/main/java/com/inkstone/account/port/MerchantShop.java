package com.inkstone.account.port;

import java.time.LocalDateTime;

/**
 * {@link MerchantShopReader} 的结果：API-021 {@code shop} 对象所需的店铺字段。
 *
 * @param logoUrl Logo 地址；未设置为 {@code null}
 * @param status 店铺状态编码 {@code OPEN} / {@code FROZEN}（database.md 5.2）
 * @param frozenReason 冻结原因，只在 {@code FROZEN} 时有值
 * @param frozenAt 冻结时刻，只在 {@code FROZEN} 时有值
 */
public record MerchantShop(
        long shopId,
        String shopName,
        String logoUrl,
        String status,
        String csHours,
        String frozenReason,
        LocalDateTime frozenAt) {}
