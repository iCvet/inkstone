package com.inkstone.integration.sms;

import com.inkstone.common.mask.Masks;

/**
 * 验证码已发送。
 *
 * @param demoCode 供页面显示的演示验证码：只有不发送真实短信的模拟适配器给出，真实短信服务一律为 {@code null}
 */
public record SmsDelivery(String demoCode) {

    /** 不输出验证码（coding-standards 4.2）。 */
    @Override
    public String toString() {
        return "SmsDelivery[demoCode=" + Masks.secret(demoCode) + "]";
    }
}
