package com.inkstone.account.service;

import com.inkstone.common.mask.Masks;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 新建的会话。
 *
 * @param token 令牌原值：只经 {@code Set-Cookie} 下发一次，服务端不保存
 * @param expiresAt 绝对过期时刻
 * @param validity 绝对有效期
 * @param isRemember 是否保持登录：是则下发有效期为 {@code validity} 的持久 Cookie，否则下发会话 Cookie
 */
public record OpenedSession(String token, LocalDateTime expiresAt, Duration validity, boolean isRemember) {

    /** 不输出令牌（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "OpenedSession[token=" + Masks.secret(token) + ", expiresAt=" + expiresAt + ", validity=" + validity
                + ", isRemember=" + isRemember + "]";
    }
}
