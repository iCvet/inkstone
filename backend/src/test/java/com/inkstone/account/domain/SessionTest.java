package com.inkstone.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SessionTest {

    private static final LocalDateTime T0 = LocalDateTime.parse("2026-11-21T14:35:00");

    @Test
    @DisplayName("database.md 4.4 有效判定：到绝对过期时刻即失效；有无操作时长的会话超时也失效")
    void expiry() {
        Session session = new Session();
        session.setLastActiveAt(T0);
        session.setExpiresAt(T0.plusHours(24));
        assertThat(session.isExpired(T0.plusHours(24).minusSeconds(1))).isFalse();
        assertThat(session.isExpired(T0.plusHours(24))).isTrue();

        session.setIdleTimeoutMinutes(120);
        assertThat(session.isExpired(T0.plusMinutes(120).minusSeconds(1))).isFalse();
        assertThat(session.isExpired(T0.plusMinutes(120))).isTrue();
    }
}
