package com.inkstone.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MutableClockTest {

    @Test
    @DisplayName("可推进时钟按北京时间设置并按整秒推进")
    void advancesInWholeSeconds() {
        MutableClock clock = MutableClock.at("2026-11-21T14:35:12");

        clock.advance(Duration.ofMillis(1999));

        assertThat(LocalDateTime.now(clock)).isEqualTo(LocalDateTime.parse("2026-11-21T14:35:13"));
        assertThat(OffsetDateTime.now(clock).getOffset().getId()).isEqualTo("+08:00");
    }

    @Test
    @DisplayName("可推进时钟可重设到指定时刻")
    void canBeSetToGivenTime() {
        MutableClock clock = MutableClock.at("2026-11-21T14:35:12");

        clock.setTo("2026-11-20T17:05:00");

        assertThat(LocalDateTime.now(clock)).isEqualTo(LocalDateTime.parse("2026-11-20T17:05:00"));
    }
}
