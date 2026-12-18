package com.inkstone.account.dto.ops;

import com.inkstone.common.mask.Masks;
import com.inkstone.common.text.CodePointLength;
import jakarta.validation.constraints.NotNull;

/** API-022 请求：长度先于登录锁定校验，超长不产生锁定记录。 */
public record OpsLoginRequest(
        @NotNull @CodePointLength(min = 1, max = 32) String username,
        @NotNull @CodePointLength(min = 1, max = 32) String password) {

    /** 不输出密码（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "OpsLoginRequest[username=" + username + ", password=" + Masks.secret(password) + "]";
    }
}
