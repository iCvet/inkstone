package com.inkstone.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

class NonCriticalHealthIndicatorTest {

    @Test
    @DisplayName("信息项可用时原样返回 UP")
    void keepsUp() {
        NonCriticalHealthIndicator indicator = new NonCriticalHealthIndicator(
                () -> Health.up().withDetail("version", "8.12.0").build());

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsEntry("version", "8.12.0");
    }

    @Test
    @DisplayName("信息项不可用时改报 DEGRADED 并保留明细")
    void downBecomesDegraded() {
        NonCriticalHealthIndicator indicator = new NonCriticalHealthIndicator(
                () -> Health.down().withDetail("error", "refused").build());

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(NonCriticalHealthIndicator.DEGRADED);
        assertThat(health.getDetails()).containsEntry("error", "refused");
    }
}
