package com.inkstone.support;

import com.inkstone.common.time.BeijingTime;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/**
 * 测试用可推进时钟：北京时间、整秒（与生产注入的 Clock 一致，coding-standards 8.4）。
 *
 * <p>集成测试中由测试线程推进、由扫描器等后台线程读取，读数对其他线程立即可见。
 */
public final class MutableClock extends Clock {

    private volatile Instant instant;

    private MutableClock(Instant instant) {
        this.instant = instant.truncatedTo(ChronoUnit.SECONDS);
    }

    /** 以北京时间的本地时刻创建，如 {@code MutableClock.at("2026-11-21T14:35:12")}。 */
    public static MutableClock at(String beijingLocalDateTime) {
        return new MutableClock(LocalDateTime.parse(beijingLocalDateTime)
                .atZone(BeijingTime.ZONE)
                .toInstant());
    }

    public void setTo(String beijingLocalDateTime) {
        this.instant = at(beijingLocalDateTime).instant();
    }

    public void advance(Duration duration) {
        this.instant = instant.plus(duration).truncatedTo(ChronoUnit.SECONDS);
    }

    @Override
    public ZoneId getZone() {
        return BeijingTime.ZONE;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        throw new UnsupportedOperationException("业务时钟固定为北京时间");
    }

    @Override
    public Instant instant() {
        return instant;
    }
}
