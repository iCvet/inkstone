package com.inkstone.account.service;

import com.inkstone.common.mask.Masks;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 已发送的验证码。
 *
 * @param expiresAt 过期时刻
 * @param resendInterval 再次获取前须等待的时长
 * @param demoCode 演示验证码；短信适配器不是 mock 时为 {@code null}
 */
public record SentSmsCode(LocalDateTime expiresAt, Duration resendInterval, String demoCode) {

    /** 不输出验证码（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "SentSmsCode[expiresAt=" + expiresAt + ", resendInterval=" + resendInterval + ", demoCode="
                + Masks.secret(demoCode) + "]";
    }
}
