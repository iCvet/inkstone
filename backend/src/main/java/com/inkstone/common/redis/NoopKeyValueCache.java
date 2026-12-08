package com.inkstone.common.redis;

import java.time.Duration;
import java.util.Optional;

/** {@link KeyValueCache} 的降级实现：不缓存，调用方直接查库（architecture.md 3.9.1）。 */
public class NoopKeyValueCache implements KeyValueCache {

    @Override
    public Optional<String> get(String key) {
        return Optional.empty();
    }

    @Override
    public void put(String key, String value, Duration ttl) {
        // 不缓存
    }

    @Override
    public void evict(String key) {
        // 无缓存可删
    }
}
