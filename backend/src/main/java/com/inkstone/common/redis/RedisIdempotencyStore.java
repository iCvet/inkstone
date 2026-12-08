package com.inkstone.common.redis;

import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/**
 * {@link IdempotencyStore} 的 Redis 实现：值为 {@code P}（处理中，{@link #PLACEHOLDER_TTL}）或 {@code D} + 首次结果 JSON
 * （{@link #RESULT_TTL}）。写入首次结果用 {@code SET XX}，只在键仍存在时原子替换。
 */
public class RedisIdempotencyStore implements IdempotencyStore {

    static final String IN_PROGRESS = "P";
    static final String DONE_PREFIX = "D";

    private static final RedisScript<String> CLAIM = RedisScript.of("""
            local v = redis.call('GET', KEYS[1])
            if v then
              return v
            end
            redis.call('SET', KEYS[1], ARGV[1], 'PX', ARGV[2])
            return false
            """, String.class);

    private final StringRedisTemplate redis;

    public RedisIdempotencyStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public Claim claim(String key) {
        String existing = redis.execute(CLAIM, List.of(key), IN_PROGRESS, String.valueOf(PLACEHOLDER_TTL.toMillis()));
        if (existing == null) {
            return Claim.acquired();
        }
        if (existing.startsWith(DONE_PREFIX)) {
            return Claim.completed(existing.substring(DONE_PREFIX.length()));
        }
        return Claim.inProgress();
    }

    @Override
    public void complete(String key, String resultJson) {
        redis.opsForValue().setIfPresent(key, DONE_PREFIX + resultJson, RESULT_TTL);
    }

    @Override
    public void release(String key) {
        redis.delete(key);
    }
}
