package com.inkstone.common.redis;

import java.time.Duration;

/**
 * 短时计数器（业务编号发号，ADR-014）：Redis {@code INCRBY}，多实例不重号；Redis 不可用时降级为进程内计数（与其他实例可能
 * 重号，由数据库唯一约束冲突重试兜底）。
 */
public interface SequenceCounter {

    /**
     * 计数加 {@code delta} 并返回加后的值；键不存在时从 0 开始，每次调用都把过期时间设为 {@code ttl}。
     *
     * @param delta ≥ 1
     */
    long incrementBy(String key, int delta, Duration ttl);
}
