package com.inkstone.common.time;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeadlinesTest {

    private static final LocalDateTime DEADLINE = LocalDateTime.parse("2026-11-21T15:05:12");

    @Test
    @DisplayName("NFR-018 截止时刻前 1 秒未到期")
    void oneSecondBeforeDeadlineIsNotExpired() {
        assertThat(Deadlines.isExpired(DEADLINE, DEADLINE.minusSeconds(1))).isFalse();
    }

    @Test
    @DisplayName("NFR-018 截止时刻当刻起按已到期处理")
    void deadlineItselfAndLaterAreExpired() {
        assertThat(Deadlines.isExpired(DEADLINE, DEADLINE)).isTrue();
        assertThat(Deadlines.isExpired(DEADLINE, DEADLINE.plusSeconds(1))).isTrue();
    }

    @Test
    @DisplayName("截止时刻或当前时刻缺失时拒绝判定")
    void rejectsNull() {
        assertThatThrownBy(() -> Deadlines.isExpired(null, DEADLINE)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Deadlines.isExpired(DEADLINE, null)).isInstanceOf(NullPointerException.class);
    }
}
