package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.system.domain.TechParamCode;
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
    @DisplayName("API-398 进程内覆盖值优先：时长类按分钟、计数类按次数、P-18 按元；清除后恢复配置值")
    void overridesTakePrecedenceUntilCleared() {
        service.override(TechParamCode.P11, 1);
        service.override(TechParamCode.P13, 2);
        service.override(TechParamCode.P14, 3);
        service.override(TechParamCode.P15, 4);
        service.override(TechParamCode.P16, 5);
        service.override(TechParamCode.P17, 6);
        service.override(TechParamCode.P18, 7);

        assertThat(service.loginLockDuration()).isEqualTo(Duration.ofMinutes(1));
        assertThat(service.guideTimeout()).isEqualTo(Duration.ofMinutes(2));
        assertThat(service.kbRefreshDelay()).isEqualTo(Duration.ofMinutes(3));
        assertThat(service.handoffRounds()).isEqualTo(4);
        assertThat(service.csIdleTimeout()).isEqualTo(Duration.ofMinutes(5));
        assertThat(service.aftersaleApplyLimit()).isEqualTo(6);
        assertThat(service.llmMonthlyBudget()).isEqualByComparingTo("7");

        service.clearOverrides();

        assertThat(service.override(TechParamCode.P11)).isEmpty();
        assertThat(service.loginLockDuration()).isEqualTo(Duration.ofMinutes(15));
        assertThat(service.llmMonthlyBudget()).isEqualByComparingTo("100");
    }

    @Test
    @DisplayName("覆盖值必须为正")
    void rejectsNonPositiveOverride() {
        assertThatThrownBy(() -> service.override(TechParamCode.P13, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
