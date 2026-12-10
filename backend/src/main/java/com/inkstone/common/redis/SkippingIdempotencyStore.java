package com.inkstone.common.redis;

/** {@link IdempotencyStore} 的降级实现：Redis 不可用时跳过幂等键检查（api.md 1.8），由业务唯一约束与条件更新兜底；忽略 token。 */
public class SkippingIdempotencyStore implements IdempotencyStore {

    @Override
    public Claim claim(String key) {
        return Claim.skipped();
    }

    @Override
    public void complete(String key, String token, String resultJson) {
        // 未占位，无需写入
    }

    @Override
    public void release(String key, String token) {
        // 未占位，无需删除
    }
}
