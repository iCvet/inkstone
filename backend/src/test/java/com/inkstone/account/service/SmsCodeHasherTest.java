package com.inkstone.account.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.account.domain.SmsPurpose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
}
