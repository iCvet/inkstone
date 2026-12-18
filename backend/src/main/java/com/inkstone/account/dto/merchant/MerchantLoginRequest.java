package com.inkstone.account.dto.merchant;

import com.inkstone.account.domain.LoginMethod;
import com.inkstone.common.mask.Masks;
import com.inkstone.common.text.CodePointLength;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * API-019 请求。
 *
 * @param phone 登录手机号：只校验长度，不按手机号格式拦截（运营账号名等也统一返回 10009）
 * @param password {@code login_method=PASSWORD} 时必填（由 service 校验）
 * @param code {@code login_method=SMS} 时必填（由 service 校验）
 */
public record MerchantLoginRequest(
        @NotNull LoginMethod loginMethod,
        @NotNull @CodePointLength(min = 1, max = 32) String phone,
        @CodePointLength(min = 1, max = 64) String password,
        @Pattern(regexp = "\\d{6}") String code) {

    /** 不输出密码与验证码，手机号脱敏（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "MerchantLoginRequest[loginMethod=" + loginMethod + ", phone=" + Masks.phone(phone) + ", password="
                + Masks.secret(password) + ", code=" + Masks.secret(code) + "]";
    }
}
