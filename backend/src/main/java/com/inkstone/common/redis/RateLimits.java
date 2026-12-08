package com.inkstone.common.redis;

import java.time.Duration;

final class RateLimits {

    private RateLimits() {}

    static void check(int limit, Duration window) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be >= 1");
        }
        if (window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("window must be positive");
        }
    }
}
