package com.inkstone.common.redis;

import java.time.Duration;

/**
 * 滑动窗口限流（api.md 1.14、architecture.md 3.9.1）：Redis 实现多实例共享计数（Lua 原子操作），Redis 不可用时降级为进程内计数，
 * 不因此拒绝服务。窗口按真实时间计算，不随测试时钟变化。
 */
public interface RateLimiter {

    /**
     * 在 {@code window} 内已放行次数小于 {@code limit} 时放行并计 1 次；被拒绝的请求不计数。
     *
     * @param key {@link RedisKeys} 生成的键（如 {@code ink:test:rl:general:203.0.113.9}），键的过期时间 = 窗口
     * @param limit 窗口内上限，≥ 1
     * @param window 窗口长度
     * @return 是否放行
     */
    boolean tryAcquire(String key, int limit, Duration window);
}
