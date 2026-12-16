package com.inkstone.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.audit.OperatorType;
import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 登录失败锁定规则（P-11、database.md 4.6）。 */
class LoginGuardTest {

    private static final LocalDateTime T0 = LocalDateTime.parse("2026-11-21T14:35:00");
    private static final Duration LOCK = Duration.ofMinutes(15);

    private final LoginGuard guard = LoginGuard.create(OperatorType.BUYER, "13800000001", T0);

    private void fail(int times, LocalDateTime at) {
        for (int i = 0; i < times; i++) {
            guard.recordFailure(at, 5, LOCK);
        }
    }

    @Test
    @DisplayName("REQ-001-AC8 第 5 次连续失败起锁定 15 分钟，第 4 次还不锁定")
    void locksAtFifthFailure() {
        fail(4, T0);
        assertThat(guard.isLocked(T0)).isFalse();
        fail(1, T0);
        assertThat(guard.getLockedUntil()).isEqualTo(T0.plusMinutes(15));
        assertThat(guard.isLocked(T0.plusMinutes(15).minusSeconds(1))).isTrue();
        assertThat(guard.isLocked(T0.plusMinutes(15))).isFalse();
    }

    @Test
    @DisplayName("锁定到期后的首次失败从 1 重新计")
    void restartsCountingAfterLockExpires() {
        fail(5, T0);
        LocalDateTime later = T0.plusMinutes(15);
        fail(1, later);
        assertThat(guard.getFailCount()).isEqualTo(1);
        assertThat(guard.isLocked(later)).isFalse();
        fail(3, later);
        assertThat(guard.isLocked(later)).isFalse();
        fail(1, later);
        assertThat(guard.isLocked(later)).isTrue();
    }

    @Test
    @DisplayName("剩余分钟数向上取整，至少 1 分钟")
    void roundsRemainingMinutesUp() {
        fail(5, T0);
        assertThat(guard.minutesUntilUnlock(T0)).isEqualTo(15);
        assertThat(guard.minutesUntilUnlock(T0.plusSeconds(1))).isEqualTo(15);
        assertThat(guard.minutesUntilUnlock(T0.plusMinutes(1))).isEqualTo(14);
        assertThat(guard.minutesUntilUnlock(T0.plusMinutes(15).minusSeconds(1))).isEqualTo(1);
    }
}
