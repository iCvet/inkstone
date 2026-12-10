package com.inkstone.common.redis;

import java.time.Duration;

/**
 * {@code Idempotency-Key} 占位与首次结果（api.md 1.8）。业务代码一般经 {@link IdempotentExecutor} 使用，不直接调用。
 *
 * <p>Redis 实现：{@code SET NX} 写「处理中」占位（{@link #PLACEHOLDER_TTL 60 秒}），占位带本请求的标识（{@link Claim#token()}，不对外
 * 暴露）；完成后只在键的值仍是<b>本请求自己的</b>占位时用首次结果替换它（{@link #RESULT_TTL 10 分钟}），失败时也只删除自己的占位
 * （api.md V1.9 1.8「占位属于本请求」，coding-standards 6-1）。降级实现<b>跳过幂等键检查</b>（每次都返回 {@link Claim#skipped()}，
 * 忽略 token），由业务唯一约束与条件更新兜底（architecture.md 3.9.1），不做进程内记录。
 */
public interface IdempotencyStore {

    /** 「处理中」占位的有效期（api.md 1.8）：覆盖首个请求的最长处理时间，与 Nginx 对应用的读超时一致。 */
    Duration PLACEHOLDER_TTL = Duration.ofSeconds(60);

    /** 首次结果的有效期（api.md 1.8）：完成时用首次结果替换占位并重新计时。 */
    Duration RESULT_TTL = Duration.ofMinutes(10);

    /** 未命中则写本请求的「处理中」占位（{@link #PLACEHOLDER_TTL}），返回带 token 的 {@code ACQUIRED}；命中则返回已有状态。 */
    Claim claim(String key);

    /**
     * 键的值仍是 {@code token} 的占位时用首次结果替换（重新计 {@link #RESULT_TTL}）；占位已过期（不存在）或已被同键的后来请求重新占位时
     * 不写入，同键重发按新请求执行。
     */
    void complete(String key, String token, String resultJson);

    /** 键的值仍是 {@code token} 的占位时删除它（业务校验失败或执行异常时，不缓存错误结果）；否则什么也不做。 */
    void release(String key, String token);

    /**
     * 占位结果。
     *
     * @param resultJson 首次结果，只有 {@code COMPLETED} 有
     * @param token 本请求占位的标识，只有 {@code ACQUIRED} 有；{@link #complete} / {@link #release} 原样传回
     */
    record Claim(State state, String resultJson, String token) {

        public static Claim acquired(String token) {
            return new Claim(State.ACQUIRED, null, token);
        }

        public static Claim inProgress() {
            return new Claim(State.IN_PROGRESS, null, null);
        }

        public static Claim completed(String resultJson) {
            return new Claim(State.COMPLETED, resultJson, null);
        }

        public static Claim skipped() {
            return new Claim(State.SKIPPED, null, null);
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
