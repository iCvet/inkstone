package com.inkstone.integration.sms;

import com.inkstone.integration.ExternalServiceException;

/** 短信端口（architecture.md 3.4，NFR-010）；适配器由 {@code inkstone.sms.provider} 选择。 */
public interface SmsPort {

    /**
     * 发送短信验证码；在事务之外调用。
     *
     * @throws ExternalServiceException 发送失败（超时、不可用、被服务商拒绝）
     */
    SmsDelivery sendVerifyCode(String phone, String code);
}
