package com.inkstone.support;

import java.time.Duration;
import java.util.function.BooleanSupplier;

/** 集成测试等待异步结果（投递器、消息到达等真实时间驱动的基础设施行为）；业务时间一律用 {@link MutableClock}。 */
public final class Poll {

    private static final long STEP_MILLIS = 200;

    private Poll() {}

    /** 每 200 毫秒检查一次，直到条件成立；超时抛出 {@link AssertionError}。 */
    public static void until(Duration timeout, String description, BooleanSupplier condition) {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() - deadline > 0) {
                throw new AssertionError("timed out after " + timeout + " waiting for " + description);
            }
            try {
                Thread.sleep(STEP_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError("interrupted while waiting for " + description, e);
            }
        }
    }
}
