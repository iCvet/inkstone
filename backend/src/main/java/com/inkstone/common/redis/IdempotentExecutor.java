package com.inkstone.common.redis;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;

/**
 * 按 {@code Idempotency-Key} 执行一次写操作（api.md 1.8 占位规则）：命中首次结果 → 原样返回（不再执行）；命中「处理中」→ 40902；
 * 未命中 → 写「处理中」占位（{@link IdempotencyStore#PLACEHOLDER_TTL 60 秒}）后执行；成功后用首次结果替换占位
 * （{@link IdempotencyStore#RESULT_TTL 10 分钟}，只在占位仍存在时写入）；抛出任何异常（业务校验失败或系统异常）都删除占位、
 * 不缓存错误结果。Redis 不可用时跳过检查直接执行。幂等只针对同一账号：键为 {@code ink:{env}:idem:{端}:{账号}:{key}}。
 *
 * <p>业务已成功、首次结果写不进去时（api.md 1.8）：
 * <ul>
 *   <li>结果序列化失败（编程错误，同一结果也无法输出给客户端）→ 删除占位后原样抛出，由全局异常处理返回 50000 并记 ERROR；
 *   <li>写入结果失败（如 Redis 中断）→ 尽力删除占位、记 WARN，<b>照常返回业务结果</b>；
 *   <li>删除占位也失败 → 只记 WARN，由占位的 60 秒过期兜底。
 * </ul>
 * 之后同键重发按新请求执行，由业务唯一约束 / 条件更新兜底（与 Redis 不可用时同一口径）。
 *
 * <p>调用位置：占位可前置到归属校验之后、业务校验之前（api.md 1.9、TL-B09）。{@code action} 应包含完整的业务事务，即本方法在
 * 事务<b>之外</b>调用（事务提交后才写入首次结果，避免回滚后仍返回「成功」）。结果经应用的 {@link JsonMapper} 序列化保存，
 * {@code resultType} 必须能由同一 JSON 反序列化回来（普通响应 record 即可）。
 */
public class IdempotentExecutor {

    private static final Logger log = LoggerFactory.getLogger(IdempotentExecutor.class);

    private final IdempotencyStore store;
    private final RedisKeys keys;
    private final JsonMapper jsonMapper;

    public IdempotentExecutor(IdempotencyStore store, RedisKeys keys, JsonMapper jsonMapper) {
        this.store = store;
        this.keys = keys;
        this.jsonMapper = jsonMapper;
    }

    /**
     * @param client 端（buyer / merchant / ops）
     * @param accountId 当前账号 ID
     * @param idempotencyKey controller 解析得到的键
     * @param resultType 首次结果的类型
     * @param action 业务执行（含业务校验与事务）
     */
    public <T> T execute(
            String client, long accountId, IdempotencyKey idempotencyKey, Class<T> resultType, Supplier<T> action) {
        String key = keys.key("idem", client, String.valueOf(accountId), idempotencyKey.value());
        IdempotencyStore.Claim claim = store.claim(key);
        switch (claim.state()) {
            case COMPLETED -> {
                return jsonMapper.readValue(claim.resultJson(), resultType);
            }
            case IN_PROGRESS -> throw BizException.of(ErrorCode.REQUEST_IN_PROGRESS);
            case SKIPPED -> {
                return action.get();
            }
            case ACQUIRED -> {
                // 继续执行
            }
        }
        T result;
        try {
            result = action.get();
        } catch (RuntimeException | Error e) {
            store.release(key);
            throw e;
        }
        String resultJson;
        try {
            resultJson = jsonMapper.writeValueAsString(result);
        } catch (RuntimeException e) {
            releaseQuietly(key);
            throw e;
        }
        try {
            store.complete(key, resultJson);
        } catch (RuntimeException e) {
            log.warn(
                    "idempotency result not saved for {}, request succeeded and repeats run as new: {}",
                    key,
                    e.toString());
            releaseQuietly(key);
        }
        return result;
    }

    /** 业务已成功后删除占位：失败只记 WARN，由占位过期兜底。 */
    private void releaseQuietly(String key) {
        try {
            store.release(key);
        } catch (RuntimeException e) {
            log.warn(
                    "idempotency placeholder {} not released, expires within {}: {}",
                    key,
                    IdempotencyStore.PLACEHOLDER_TTL,
                    e.toString());
        }
    }
}
