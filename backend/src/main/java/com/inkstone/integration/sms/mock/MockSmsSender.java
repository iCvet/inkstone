package com.inkstone.integration.sms.mock;

import com.inkstone.common.mask.Masks;
import com.inkstone.integration.sms.SmsDelivery;
import com.inkstone.integration.sms.SmsPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** {@code inkstone.sms.provider=mock}：不发送短信，返回演示验证码；日志只记脱敏手机号，不记验证码。 */
@Component
@ConditionalOnProperty(name = "inkstone.sms.provider", havingValue = "mock")
public class MockSmsSender implements SmsPort {

    private static final Logger log = LoggerFactory.getLogger(MockSmsSender.class);

    @Override
    public SmsDelivery sendVerifyCode(String phone, String code) {
        log.info("mock sms verify code sent: phone={}", Masks.phone(phone));
        return new SmsDelivery(code);
    }
}
