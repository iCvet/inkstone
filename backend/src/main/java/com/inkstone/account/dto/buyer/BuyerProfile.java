package com.inkstone.account.dto.buyer;

import com.inkstone.account.domain.Buyer;
import com.inkstone.common.mask.Masks;

/** 买家本人资料（API-007 的 {@code buyer} 对象）：手机号脱敏，只给出是否已设置密码。 */
public record BuyerProfile(long buyerId, String nickname, String phoneMasked, boolean hasPassword) {

    public static BuyerProfile of(Buyer buyer) {
        return new BuyerProfile(buyer.getId(), buyer.getNickname(), Masks.phone(buyer.getPhone()), buyer.hasPassword());
    }
}
