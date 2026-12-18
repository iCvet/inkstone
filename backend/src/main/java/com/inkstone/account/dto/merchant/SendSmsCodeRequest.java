package com.inkstone.account.dto.merchant;

import com.inkstone.account.domain.SmsPurpose;
import com.inkstone.account.dto.Phone;
import com.inkstone.common.mask.Masks;
import jakarta.validation.constraints.NotNull;

/** API-018 请求：用途白名单 {@code MERCHANT_LOGIN} / {@code MERCHANT_REGISTER} 由 service 校验。 */
public record SendSmsCodeRequest(
        @NotNull @Phone String phone, @NotNull SmsPurpose purpose) {

    /** 手机号脱敏（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "SendSmsCodeRequest[phone=" + Masks.phone(phone) + ", purpose=" + purpose + "]";
    }
}
