package com.inkstone.common.redis;

import java.util.ArrayList;
import java.util.List;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * 删除本环境的全部 Redis 键（API-397 第 4 步：{@code SCAN MATCH ink:test:*} 分批 {@code UNLINK}）。只在 test profile 装配，且只接受
 * {@code {env} = test}；遍历键只允许用于测试辅助，业务路径禁止 {@code SCAN}（architecture.md 3.9.4）。Redis 不可用时抛出异常，由调用方
 * 作为该步骤失败处理。
 */
public class RedisEnvKeyCleaner {

    static final int BATCH_SIZE = 500;

    private final StringRedisTemplate redis;
    private final RedisKeys keys;

    public RedisEnvKeyCleaner(StringRedisTemplate redis, RedisKeys keys) {
        if (!"test".equals(keys.env())) {
            throw new IllegalStateException("redis key cleanup is only allowed for env 'test', got " + keys.env());
        }
        this.redis = redis;
        this.keys = keys;
    }

    /** 删除 {@code ink:test:*}，返回删除的键数。 */
    public long deleteAll() {
        String pattern = RedisKeys.ROOT + ":" + keys.env() + ":*";
        long deleted = 0;
        List<String> batch = new ArrayList<>(BATCH_SIZE);
        try (Cursor<String> cursor = redis.scan(
                ScanOptions.scanOptions().match(pattern).count(BATCH_SIZE).build())) {
            while (cursor.hasNext()) {
                batch.add(cursor.next());
                if (batch.size() == BATCH_SIZE) {
                    deleted += unlink(batch);
                }
            }
        }
        return deleted + unlink(batch);
    }

    private long unlink(List<String> batch) {
        if (batch.isEmpty()) {
            return 0;
        }
        Long count = redis.unlink(batch);
        batch.clear();
        return count == null ? 0 : count;
    }
}
