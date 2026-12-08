package com.inkstone.common.redis;

import java.time.Duration;

/**
 * {@code Idempotency-Key} 占位与首次结果（api.md 1.8）。业务代码一般经 {@link IdempotentExecutor} 使用，不直接调用。
 *
 * <p>Redis 实现：{@code SET NX} 写「处理中」占位（{@link #PLACEHOLDER_TTL 60 秒}），完成后只在占位仍存在时用首次结果替换它
 * （{@link #RESULT_TTL 10 分钟}）。降级实现<b>跳过幂等键检查</b>（每次都返回 {@link Claim#skipped()}），由业务唯一约束与条件更新兜底
 * （architecture.md 3.9.1），不做进程内记录。
 */
public interface IdempotencyStore {

    /** 「处理中」占位的有效期（api.md 1.8）：覆盖首个请求的最长处理时间，与 Nginx 对应用的读超时一致。 */
    Duration PLACEHOLDER_TTL = Duration.ofSeconds(60);

    /** 首次结果的有效期（api.md 1.8）：完成时用首次结果替换占位并重新计时。 */
    Duration RESULT_TTL = Duration.ofMinutes(10);

    /** 未命中则写「处理中」占位（{@link #PLACEHOLDER_TTL}）；命中则返回已有状态。 */
    Claim claim(String key);

    /**
     * 用首次结果替换占位（重新计 {@link #RESULT_TTL}）；占位已过期（不存在）时不写入，同键重发按新请求执行。
     */
    void complete(String key, String resultJson);

    /** 删除占位（业务校验失败或执行异常时，不缓存错误结果）。 */
    void release(String key);

    /** 占位结果。 */
    record Claim(State state, String resultJson) {

        public static Claim acquired() {
            return new Claim(State.ACQUIRED, null);
        }

        public static Claim inProgress() {
            return new Claim(State.IN_PROGRESS, null);
        }

        public static Claim completed(String resultJson) {
            return new Claim(State.COMPLETED, resultJson);
        }

        public static Claim skipped() {
            return new Claim(State.SKIPPED, null);
        }
    }

    enum State {
        /** 本请求取得占位，应执行业务并在成功后写入结果。 */
        ACQUIRED,
        /** 同键的首个请求尚未完成 → 40902。 */
        IN_PROGRESS,
        /** 已有首次结果 → 原样返回。 */
        COMPLETED,
        /** Redis 不可用，跳过幂等键检查直接执行。 */
        SKIPPED
    }
}
