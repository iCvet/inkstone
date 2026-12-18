package com.inkstone.account.dto.ops;

import com.inkstone.common.mask.Masks;
import com.inkstone.common.text.CodePointLength;
import com.inkstone.common.text.CodePoints;
import jakarta.validation.constraints.NotNull;

/** API-022 请求：长度先于登录锁定校验，超长不产生锁定记录。 */
public record OpsLoginRequest(
        @NotNull @CodePointLength(min = 1, max = 32) String username,
        @NotNull @CodePointLength(min = 1, max = 32) String password) {

    /**
     * 不输出密码（coding-standards 4.2）；账号名同样不输出（误把密码填进账号框时不进日志），与登录锁定日志对登录标识的遮蔽口径一致，只给长度。
     */
    @Override
    public String toString() {
        return "OpsLoginRequest[username=" + (username == null ? null : "(" + CodePoints.length(username) + " chars)")
                + ", password=" + Masks.secret(password) + "]";
    }
}
