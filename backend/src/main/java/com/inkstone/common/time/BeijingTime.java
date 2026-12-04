package com.inkstone.common.time;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

/** 北京时间与业务时钟（NFR-018）。 */
public final class BeijingTime {

    public static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private static final Duration ONE_SECOND = Duration.ofSeconds(1);

    private BeijingTime() {}

    /** 应用注入的系统时钟：北京时间、截断到秒。 */
    public static Clock systemClock() {
        return truncatedToSeconds(Clock.systemUTC());
    }

    /**
     * 把任意时钟包装为北京时间、截断到秒的时钟。
     *
     * <p>截断而不是四舍五入：DATETIME(0) 会把毫秒四舍五入进位，写库时刻与截止判定必须都是整秒，
     * 否则 12.999 秒写入后变成 13 秒，截止边界不稳定（TL-A05）。
     */
    public static Clock truncatedToSeconds(Clock base) {
        return Clock.tick(base.withZone(ZONE), ONE_SECOND);
    }
}
