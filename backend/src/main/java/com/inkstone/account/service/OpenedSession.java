package com.inkstone.account.service;

import com.inkstone.common.mask.Masks;
import java.time.LocalDateTime;

/**
 * 新建的会话。
 *
 * @param token 令牌原值：只经 {@code Set-Cookie} 下发一次，服务端不保存
 * @param expiresAt 绝对过期时刻
 */
public record OpenedSession(String token, LocalDateTime expiresAt) {

    /** 不输出令牌（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "OpenedSession[token=" + Masks.secret(token) + ", expiresAt=" + expiresAt + "]";
    }
}
