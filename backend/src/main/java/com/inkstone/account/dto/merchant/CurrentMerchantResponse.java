package com.inkstone.account.dto.merchant;

import com.inkstone.account.domain.Merchant;
import com.inkstone.account.domain.MerchantRole;
import com.inkstone.account.port.MerchantShop;
import com.inkstone.common.mask.Masks;
import com.inkstone.common.time.BeijingTime;
import java.time.OffsetDateTime;

/**
 * API-019 / 021 响应：当前商家身份。
 *
 * @param phoneMasked 登录手机号（脱敏）
 * @param shop 经营的店铺；申请人为 {@code null}
 * @param application 入驻申请（申请人时返回，S3 T-095 接入）；目前恒为 {@code null}
 */
public record CurrentMerchantResponse(
        MerchantRole role, long merchantId, String phoneMasked, Shop shop, Application application) {

    /**
     * @param shop 经营的店铺；申请人为 {@code null}
     */
    public static CurrentMerchantResponse of(MerchantRole role, Merchant merchant, MerchantShop shop) {
        return new CurrentMerchantResponse(
                role, merchant.getId(), Masks.phone(merchant.getPhone()), shop == null ? null : Shop.of(shop), null);
    }

    /**
     * 店铺：ShopBrief 三个字段加状态、客服时间与冻结信息。
     *
     * @param logoUrl 未设置为 {@code null}
     * @param status {@code OPEN} / {@code FROZEN}
     * @param frozenReason 只在 {@code FROZEN} 时有值
     * @param frozenAt 只在 {@code FROZEN} 时有值
     */
    public record Shop(
            long shopId,
            String shopName,
            String logoUrl,
            String status,
            String csHours,
            String frozenReason,
            OffsetDateTime frozenAt) {

        static Shop of(MerchantShop shop) {
            return new Shop(
                    shop.shopId(),
                    shop.shopName(),
                    shop.logoUrl(),
                    shop.status(),
                    shop.csHours(),
                    shop.frozenReason(),
                    shop.frozenAt() == null
                            ? null
                            : shop.frozenAt().atZone(BeijingTime.ZONE).toOffsetDateTime());
        }
    }

    /** 入驻申请概要（database.md 5.2 申请状态）。 */
    public record Application(long applicationId, String status, String shopName) {}
}
