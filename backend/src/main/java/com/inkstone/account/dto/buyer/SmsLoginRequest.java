package com.inkstone.account.dto.buyer;

import com.inkstone.account.dto.Phone;
import com.inkstone.common.mask.Masks;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * API-002 请求。
 *
 * @param agreeTerms 是否勾选协议；只有手机号未注册时要求为 {@code true}
 * @param isRemember 「7 天内免登录」，缺省 {@code false}
 */
public record SmsLoginRequest(
        @NotNull @Phone String phone,
        @NotNull @Pattern(regexp = "\\d{6}") String code,
        @NotNull Boolean agreeTerms,
        Boolean isRemember) {

    public SmsLoginRequest {
        isRemember = isRemember != null && isRemember;
    }

    /** 不输出验证码，手机号脱敏（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "SmsLoginRequest[phone=" + Masks.phone(phone) + ", code=" + Masks.secret(code) + ", agreeTerms="
                + agreeTerms + ", isRemember=" + isRemember + "]";
    }
}
