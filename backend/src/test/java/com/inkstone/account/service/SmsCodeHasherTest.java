package com.inkstone.account.service;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.account.domain.SmsPurpose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

/** 验证码的 HMAC（database.md 4.5）。 */
class SmsCodeHasherTest {

    private static final String PHONE = "13800000001";

    @Test
    @DisplayName("哈希绑定手机号与用途：任一不同都不匹配")
    void boundToPhoneAndPurpose() {
        SmsCodeHasher hasher = new SmsCodeHasher("unit-test-key");
        String hash = hasher.hash(PHONE, SmsPurpose.BUYER_LOGIN, "482913");

        assertThat(hash).matches("[0-9a-f]{64}");
        assertThat(hasher.matches(hash, PHONE, SmsPurpose.BUYER_LOGIN, "482913"))
                .isTrue();
        assertThat(hasher.matches(hash, PHONE, SmsPurpose.BUYER_LOGIN, "482914"))
                .isFalse();
        assertThat(hasher.matches(hash, PHONE, SmsPurpose.MERCHANT_LOGIN, "482913"))
                .isFalse();
        assertThat(hasher.matches(hash, "13800000002", SmsPurpose.BUYER_LOGIN, "482913"))
                .isFalse();
    }

    @Test
    @DisplayName("配置了密钥时各实例一致；未配置时每个实例随机生成")
    void keySource() {
        String configured = new SmsCodeHasher("unit-test-key").hash(PHONE, SmsPurpose.BUYER_LOGIN, "482913");
        assertThat(new SmsCodeHasher("unit-test-key").hash(PHONE, SmsPurpose.BUYER_LOGIN, "482913"))
                .isEqualTo(configured);
        String random = new SmsCodeHasher("").hash(PHONE, SmsPurpose.BUYER_LOGIN, "482913");
        assertThat(new SmsCodeHasher("").hash(PHONE, SmsPurpose.BUYER_LOGIN, "482913"))
                .isNotEqualTo(random);
    }

    @Test
    @DisplayName("未配置密钥时启动记 1 条 INFO；配置了密钥时不记日志，密钥不出现在日志中")
    void logsWhenUsingRandomKey() {
        Logger logger = (Logger) LoggerFactory.getLogger(SmsCodeHasher.class);
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
        try {
            new SmsCodeHasher("unit-test-key");
            assertThat(logs.list).isEmpty();

            new SmsCodeHasher("");
            assertThat(logs.list).singleElement().satisfies(event -> {
                assertThat(event.getLevel()).isEqualTo(Level.INFO);
                // 固定文案、没有参数：不可能带出密钥
                assertThat(event.getFormattedMessage())
                        .isEqualTo("inkstone.sms.code-hash-secret not configured, using a random key for this process");
            });
        } finally {
            logger.detachAppender(logs);
        }
    }
}
