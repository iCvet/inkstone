package com.inkstone.account.service;

import com.inkstone.account.domain.Merchant;
import com.inkstone.account.domain.MerchantRole;
import com.inkstone.account.port.MerchantShop;

/**
 * 当前商家身份（API-019 / 021）。
 *
 * @param shop 经营的店铺；尚未开通（申请人）时为 {@code null}
 */
public record MerchantIdentity(Merchant merchant, MerchantShop shop) {

    /** 已开通店铺为商家，否则为入驻申请人。 */
    public MerchantRole role() {
        return shop == null ? MerchantRole.APPLICANT : MerchantRole.MERCHANT;
    }
}
