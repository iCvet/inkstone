package com.inkstone.common.redis;

import java.time.Duration;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/** {@link PresenceRegistry} 的 Redis 实现：有序集合，成员为连接 ID、分值为过期时刻（Redis 服务器时间，毫秒）。 */
public class RedisPresenceRegistry implements PresenceRegistry {

    /** 写入一项（过期时刻 = now + ARGV[2]），清掉已过期项，键过期时间不短于该项。ARGV[2] = 0 时移除该项。 */
    private static final RedisScript<Long> UPSERT = RedisScript.of("""
            local t = redis.call('TIME')
            local now = tonumber(t[1]) * 1000 + math.floor(tonumber(t[2]) / 1000)
            local ttl = tonumber(ARGV[2])
            redis.call('ZREMRANGEBYSCORE', KEYS[1], '-inf', now)
            if ttl <= 0 then
              redis.call('ZREM', KEYS[1], ARGV[1])
              return redis.call('ZCARD', KEYS[1])
            end
            redis.call('ZADD', KEYS[1], now + ttl, ARGV[1])
            if redis.call('PTTL', KEYS[1]) < ttl then
              redis.call('PEXPIRE', KEYS[1], ttl)
            end
            return redis.call('ZCARD', KEYS[1])
            """, Long.class);

    private static final RedisScript<Long> COUNT = RedisScript.of("""
            local t = redis.call('TIME')
            local now = tonumber(t[1]) * 1000 + math.floor(tonumber(t[2]) / 1000)
            return redis.call('ZCOUNT', KEYS[1], '(' .. now, '+inf')
            """, Long.class);

    private final StringRedisTemplate redis;

    public RedisPresenceRegistry(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public void heartbeat(String key, String connectionId, Duration ttl) {
        if (ttl.isNegative() || ttl.isZero()) {
            throw new IllegalArgumentException("ttl must be positive");
        }
        redis.execute(UPSERT, List.of(key), connectionId, String.valueOf(ttl.toMillis()));
    }

    @Override
    public void leave(String key, String connectionId, Duration grace) {
        redis.execute(UPSERT, List.of(key), connectionId, String.valueOf(Math.max(0, grace.toMillis())));
    }

    @Override
    public boolean isPresent(String key) {
        Long count = redis.execute(COUNT, List.of(key));
        return count != null && count > 0;
    }
}
