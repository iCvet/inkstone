package com.inkstone.common.redis;

import java.time.Duration;
import java.util.Optional;

/**
 * 可丢失的读缓存（业务参数、字典、会话行等，architecture.md 3.9.1、coding-standards 7.2-6）：值为字符串（调用方自行序列化）。
 * 先写数据库、事务提交后 {@link #evict}；未命中时查库回填。
 *
 * <p>Redis 不可用时的降级实现<b>不缓存</b>（总是未命中、写入忽略），即「直接查库」：多实例下进程内缓存无法随修改失效。
 */
public interface KeyValueCache {

    Optional<String> get(String key);

    /** @param ttl 必须为正（所有键都带过期时间） */
    void put(String key, String value, Duration ttl);

    void evict(String key);
}
