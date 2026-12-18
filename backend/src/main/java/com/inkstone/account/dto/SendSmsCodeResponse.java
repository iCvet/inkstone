package com.inkstone.account.dto;

import com.inkstone.common.mask.Masks;
import java.time.OffsetDateTime;

/**
 * 获取短信验证码的响应（API-001 / 018）。
 *
 * @param resendAfterSeconds 距可再次获取的秒数
 * @param expiresAt 本验证码过期时刻
 * @param demoCode 演示验证码；只有短信适配器为 mock 时有值
 * @param phoneMasked 实际发送到的手机号（脱敏）
 */
public record SendSmsCodeResponse(
        long resendAfterSeconds, OffsetDateTime expiresAt, String demoCode, String phoneMasked) {

    /** 不输出验证码（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "SendSmsCodeResponse[resendAfterSeconds=" + resendAfterSeconds + ", expiresAt=" + expiresAt
                + ", demoCode=" + Masks.secret(demoCode) + ", phoneMasked=" + phoneMasked + "]";
    }
}
