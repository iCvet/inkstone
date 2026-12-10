package com.inkstone.common.redis;

import java.util.List;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/**
 * {@link IdempotencyStore} 的 Redis 实现：值为 {@code P} + 本请求 token（处理中，{@link #PLACEHOLDER_TTL}）或 {@code D} + 首次结果 JSON
 * （{@link #RESULT_TTL}）。写入首次结果与删除占位各用一段 Lua 原子地「比较后替换 / 比较后删除」：键的值仍是本请求自己的占位才生效
 * （coding-standards 6-1）。
 */
public class RedisIdempotencyStore implements IdempotencyStore {

    static final String IN_PROGRESS_PREFIX = "P";
    static final String DONE_PREFIX = "D";

    private static final RedisScript<String> CLAIM = RedisScript.of("""
            local v = redis.call('GET', KEYS[1])
            if v then
              return v
            end
            redis.call('SET', KEYS[1], ARGV[1], 'PX', ARGV[2])
            return false
            """, String.class);

    private static final RedisScript<Long> COMPLETE = RedisScript.of("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then
              redis.call('SET', KEYS[1], ARGV[2], 'PX', ARGV[3])
              return 1
            end
            return 0
            """, Long.class);

    private static final RedisScript<Long> RELEASE = RedisScript.of("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then
              return redis.call('DEL', KEYS[1])
            end
            return 0
            """, Long.class);

    private final StringRedisTemplate redis;

    public RedisIdempotencyStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public Claim claim(String key) {
        String token = UUID.randomUUID().toString();
        String existing =
                redis.execute(CLAIM, List.of(key), placeholder(token), String.valueOf(PLACEHOLDER_TTL.toMillis()));
        if (existing == null) {
            return Claim.acquired(token);
        }
        if (existing.startsWith(DONE_PREFIX)) {
            return Claim.completed(existing.substring(DONE_PREFIX.length()));
        }
        return Claim.inProgress();
    }

    @Override
    public void complete(String key, String token, String resultJson) {
        redis.execute(
                COMPLETE,
                List.of(key),
                placeholder(token),
                DONE_PREFIX + resultJson,
                String.valueOf(RESULT_TTL.toMillis()));
    }

    @Override
    public void release(String key, String token) {
        redis.execute(RELEASE, List.of(key), placeholder(token));
    }

    private static String placeholder(String token) {
        return IN_PROGRESS_PREFIX + token;
    }
}
