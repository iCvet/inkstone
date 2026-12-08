package com.inkstone.common.redis;

import java.time.Duration;
import java.util.Optional;

/**
 * 会话行缓存（ADR-006、architecture.md 3.9.1）：以数据库 {@code acc_session} 为准，缓存 ≤ 60 秒；退出时同时删除。键
 * {@code ink:{env}:account:session:{令牌摘要}}（不用令牌原值）。Redis 不可用时总是未命中，直接查库，功能不变。
 */
public class SessionCache {

    /** 会话缓存时长（architecture.md 3.9.4）。 */
    public static final Duration TTL = Duration.ofSeconds(60);

    private final KeyValueCache cache;
    private final RedisKeys keys;

    public SessionCache(KeyValueCache cache, RedisKeys keys) {
        this.cache = cache;
        this.keys = keys;
    }

    public Optional<String> get(String tokenDigest) {
        return cache.get(key(tokenDigest));
    }

    public void put(String tokenDigest, String sessionJson) {
        cache.put(key(tokenDigest), sessionJson, TTL);
    }

    public void evict(String tokenDigest) {
        cache.evict(key(tokenDigest));
    }

    private String key(String tokenDigest) {
        return keys.key("account", "session", tokenDigest);
    }
}
