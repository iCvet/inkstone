package com.inkstone.common.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BeijingTimeTest {

    @Test
    @DisplayName("TL-A05 注入的 Clock 截断到秒：.999 毫秒不进位")
    void truncatesMillisWithoutRoundingUp() {
        Clock base = Clock.fixed(Instant.parse("2026-11-21T06:35:12.999Z"), ZoneOffset.UTC);

        Clock clock = BeijingTime.truncatedToSeconds(base);

        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-11-21T06:35:12Z"));
    }

    @Test
    @DisplayName("NFR-018 注入的 Clock 固定为北京时间")
    void usesBeijingZone() {
        Clock base = Clock.fixed(Instant.parse("2026-11-21T06:35:12Z"), ZoneOffset.UTC);

        Clock clock = BeijingTime.truncatedToSeconds(base);

        assertThat(clock.getZone()).isEqualTo(BeijingTime.ZONE);
        assertThat(LocalDateTime.now(clock)).isEqualTo(LocalDateTime.parse("2026-11-21T14:35:12"));
    }

    @Test
    @DisplayName("系统时钟读数为整秒")
    void systemClockHasNoSubSecondPart() {
        Clock clock = new ClockConfig().clock();

        assertThat(clock.getZone()).isEqualTo(BeijingTime.ZONE);
        assertThat(clock.instant().getNano()).isZero();
    }
}
