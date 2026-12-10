package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.system.domain.TechParamOverride;
import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TechParamServiceTest {

    static TechParamProperties defaults() {
        return new TechParamProperties(
                new TechParamProperties.SmsCode(6, Duration.ofMinutes(5), Duration.ofSeconds(60), 10),
                new TechParamProperties.LoginLock(5, Duration.ofMinutes(15)),
                new TechParamProperties.GuideLimit(500, 10, 30, 200),
                Duration.ofSeconds(30),
                Duration.ofMinutes(5),
                20,
                Duration.ofMinutes(30),
                3,
                new BigDecimal("100"));
    }

    private final TechParamService service = new TechParamService(defaults());

    @Test
    @DisplayName("PRD 4.3 P-10～P-18 未覆盖时取配置值")
    void readsConfiguredValues() {
        assertThat(service.smsCode().dailyLimit()).isEqualTo(10);
        assertThat(service.loginMaxFailures()).isEqualTo(5);
        assertThat(service.loginLockDuration()).isEqualTo(Duration.ofMinutes(15));
        assertThat(service.guideLimit().sitePerMinute()).isEqualTo(200);
        assertThat(service.guideTimeout()).isEqualTo(Duration.ofSeconds(30));
        assertThat(service.kbRefreshDelay()).isEqualTo(Duration.ofMinutes(5));
        assertThat(service.handoffRounds()).isEqualTo(20);
        assertThat(service.csIdleTimeout()).isEqualTo(Duration.ofMinutes(30));
        assertThat(service.aftersaleApplyLimit()).isEqualTo(3);
        assertThat(service.llmMonthlyBudget()).isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("API-398 V1.7 进程内覆盖逐项生效、单位取自然单位（P-10 有效期分钟 / 重发间隔秒 / 日上限次，P-11 两项，P-13 秒）；清除后恢复")
    void overridesTakePrecedenceUntilCleared() {
        service.override(TechParamOverride.P10_TTL, 2);
        service.override(TechParamOverride.P10_RESEND_INTERVAL, 5);
        service.override(TechParamOverride.P10_DAILY_LIMIT, 3);
        service.override(TechParamOverride.P11_LOCK_DURATION, 1);
        service.override(TechParamOverride.P11_MAX_FAILURES, 2);
        service.override(TechParamOverride.P13, 2);
        service.override(TechParamOverride.P14, 3);
        service.override(TechParamOverride.P15, 4);
        service.override(TechParamOverride.P16, 5);
        service.override(TechParamOverride.P17, 6);

        assertThat(service.smsCode())
                .isEqualTo(new TechParamProperties.SmsCode(6, Duration.ofMinutes(2), Duration.ofSeconds(5), 3));
        assertThat(service.loginLockDuration()).isEqualTo(Duration.ofMinutes(1));
        assertThat(service.loginMaxFailures()).isEqualTo(2);
        assertThat(service.guideTimeout()).isEqualTo(Duration.ofSeconds(2));
        assertThat(service.kbRefreshDelay()).isEqualTo(Duration.ofMinutes(3));
        assertThat(service.handoffRounds()).isEqualTo(4);
        assertThat(service.csIdleTimeout()).isEqualTo(Duration.ofMinutes(5));
        assertThat(service.aftersaleApplyLimit()).isEqualTo(6);

        service.clearOverrides();

        assertThat(service.override(TechParamOverride.P11_LOCK_DURATION)).isEmpty();
        assertThat(service.smsCode()).isEqualTo(defaults().smsCode());
        assertThat(service.loginLockDuration()).isEqualTo(Duration.ofMinutes(15));
        assertThat(service.loginMaxFailures()).isEqualTo(5);
    }

    @Test
    @DisplayName("覆盖值必须为正")
    void rejectsNonPositiveOverride() {
        assertThatThrownBy(() -> service.override(TechParamOverride.P13, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
