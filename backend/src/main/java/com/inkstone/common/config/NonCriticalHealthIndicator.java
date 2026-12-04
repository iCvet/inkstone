package com.inkstone.common.config;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.health.contributor.Status;

/** 信息项健康指标：被包装的指标非 UP 时改报 DEGRADED（排序低于 UP，不拉低整体状态），保留原有明细。 */
public class NonCriticalHealthIndicator implements HealthIndicator {

    /** 已降级：依赖不可用但有降级实现；HTTP 状态按 200 处理。 */
    public static final Status DEGRADED = new Status("DEGRADED");

    private final HealthIndicator delegate;

    public NonCriticalHealthIndicator(HealthIndicator delegate) {
        this.delegate = delegate;
    }

    @Override
    public Health health(boolean includeDetails) {
        Health health = delegate.health(includeDetails);
        if (health == null || Status.UP.equals(health.getStatus())) {
            return health;
        }
        return Health.status(DEGRADED).withDetails(health.getDetails()).build();
    }

    @Override
    public Health health() {
        return health(true);
    }
}
