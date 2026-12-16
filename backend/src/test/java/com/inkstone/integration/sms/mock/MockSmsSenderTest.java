package com.inkstone.integration.sms.mock;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.integration.sms.SmsDelivery;
import com.inkstone.integration.sms.SmsPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class MockSmsSenderTest {

    @Test
    @DisplayName("REQ-001 规则 2：返回演示验证码；日志与 toString 不含验证码和完整手机号")
    void returnsDemoCodeWithoutLoggingIt() {
        Logger logger = (Logger) LoggerFactory.getLogger(MockSmsSender.class);
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
        try {
            SmsDelivery delivery = new MockSmsSender().sendVerifyCode("13800000001", "482913");

            assertThat(delivery.demoCode()).isEqualTo("482913");
            assertThat(delivery.toString()).doesNotContain("482913");
            assertThat(logs.list)
                    .singleElement()
                    .extracting(ILoggingEvent::getFormattedMessage)
                    .asString()
                    .contains("138****0001")
                    .doesNotContain("482913", "13800000001");
        } finally {
            logger.detachAppender(logs);
        }
    }

    @Test
    @DisplayName("只在 inkstone.sms.provider=mock 时装配，其他取值不会返回演示验证码")
    void onlyForMockProvider() {
        ApplicationContextRunner runner = new ApplicationContextRunner().withUserConfiguration(MockSmsSender.class);
        runner.withPropertyValues("inkstone.sms.provider=mock")
                .run(context -> assertThat(context).hasSingleBean(SmsPort.class));
        runner.withPropertyValues("inkstone.sms.provider=aliyun")
                .run(context -> assertThat(context).doesNotHaveBean(SmsPort.class));
        runner.run(context -> assertThat(context).doesNotHaveBean(SmsPort.class));
    }
}
