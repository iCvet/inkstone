package com.inkstone.common.redis;

import java.time.Duration;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/** {@link SequenceCounter} 的 Redis 实现：{@code INCRBY} 与 {@code PEXPIRE} 在同一脚本中原子执行。 */
public class RedisSequenceCounter implements SequenceCounter {

    private static final RedisScript<Long> SCRIPT = RedisScript.of("""
            local v = redis.call('INCRBY', KEYS[1], ARGV[1])
            redis.call('PEXPIRE', KEYS[1], ARGV[2])
            return v
            """, Long.class);

    private final StringRedisTemplate redis;

    public RedisSequenceCounter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public long incrementBy(String key, int delta, Duration ttl) {
        LocalSequenceCounter.checkDelta(delta);
        Long value = redis.execute(SCRIPT, List.of(key), String.valueOf(delta), String.valueOf(ttl.toMillis()));
        if (value == null) {
            throw new IllegalStateException("INCRBY returned no value");
        }
        return value;
    }
}
