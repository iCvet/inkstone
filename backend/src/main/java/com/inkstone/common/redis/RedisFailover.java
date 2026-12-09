package com.inkstone.common.redis;

import io.lettuce.core.RedisCommandExecutionException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.function.LongSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;

/**
 * Redis 连接失败时自动切换到进程内降级实现（architecture.md 3.9.4、coding-standards 7.2-5）。
 *
 * <p>每项能力有一个接口和两个实现；{@link #wrap} 生成的代理先调 Redis 实现，遇到连接失败、命令超时、连接中断（{@link RedisSystemException}，命令执行错误除外）时记 WARN
 * 并改调降级实现，此后 {@code retryInterval} 内直接走降级实现（避免每次请求都等连接超时），到期后再试 Redis，成功即切回并记
 * INFO。所有能力共用一个状态：Redis 是同一个服务，一处失败即视为整体不可用。其他异常（参数错误，以及 Redis 返回的命令执行错误如 Lua 脚本错误、{@code WRONGTYPE} 等编程问题）原样抛出，不降级。
 */
public class RedisFailover {

    private static final Logger log = LoggerFactory.getLogger(RedisFailover.class);

    private final long retryIntervalNanos;
    private final LongSupplier nanoTime;

    private volatile boolean down;
    private volatile long retryAtNanos;
    private volatile String lastFailure;

    public RedisFailover(Duration retryInterval) {
        this(retryInterval, System::nanoTime);
    }

    RedisFailover(Duration retryInterval, LongSupplier nanoTime) {
        this.retryIntervalNanos = retryInterval.toNanos();
        this.nanoTime = nanoTime;
    }

    /** 降级后再试 Redis 的间隔。 */
    public Duration retryInterval() {
        return Duration.ofNanos(retryIntervalNanos);
    }

    /** 当前是否处于降级状态。 */
    public boolean isDown() {
        return down;
    }

    /**
     * 生成能力接口的故障切换代理。
     *
     * @param type 能力接口
     * @param redis Redis 实现
     * @param fallback 进程内降级实现
     */
    public <T> T wrap(Class<T> type, T redis, T fallback) {
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return invoke(method, redis, args);
            }
            return call(type.getSimpleName(), method, redis, fallback, args);
        };
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }

    private Object call(String capability, Method method, Object redis, Object fallback, Object[] args)
            throws Throwable {
        if (!redisAttemptDue()) {
            return invoke(method, fallback, args);
        }
        Object result;
        try {
            result = invoke(method, redis, args);
        } catch (RuntimeException e) {
            if (!isUnavailable(e)) {
                throw e;
            }
            markDown(capability, e);
            return invoke(method, fallback, args);
        }
        if (down) {
            markUp();
        }
        return result;
    }

    /** 现在是否该访问 Redis：未降级时总是；降级后只在 {@code retryInterval} 到期后。供 {@code redis} 健康指标共用（包内）。 */
    boolean redisAttemptDue() {
        return !down || nanoTime.getAsLong() - retryAtNanos >= 0;
    }

    /** 最近一次进入 / 维持降级的异常摘要（类名与消息）；未降级时为 {@code null}。供 {@code redis} 健康指标报告（包内）。 */
    String lastFailure() {
        return down ? lastFailure : null;
    }

    /**
     * 健康探测的结果报告（包内）：与业务访问效果相同——不可用类异常进入 / 维持降级（首次记 WARN），成功即切回（记 INFO）。其他异常不改变
     * 状态。
     *
     * @param failure 探测失败的异常；成功时为 {@code null}
     */
    void reportProbe(String source, RuntimeException failure) {
        if (failure == null) {
            if (down) {
                markUp();
            }
        } else if (isUnavailable(failure)) {
            markDown(source, failure);
        }
    }

    /** 连接失败、命令超时、连接中断（命令执行错误除外）：Redis 不可用。 */
    static boolean isUnavailable(RuntimeException e) {
        if (e instanceof RedisConnectionFailureException || e instanceof QueryTimeoutException) {
            return true;
        }
        return e instanceof RedisSystemException system && !isCommandError(system);
    }

    /**
     * Redis 已执行命令并返回错误（Lua 脚本错误、{@code WRONGTYPE} 等，Lettuce 的 {@link RedisCommandExecutionException}）：
     * 是编程问题而不是 Redis 不可用，原样抛出。其余 {@link RedisSystemException}（如连接被关闭）按不可用处理。
     */
    static boolean isCommandError(RedisSystemException e) {
        for (Throwable cause = e.getCause(); cause != null; cause = cause.getCause()) {
            if (cause instanceof RedisCommandExecutionException) {
                return true;
            }
        }
        return false;
    }

    private synchronized void markDown(String capability, RuntimeException cause) {
        retryAtNanos = nanoTime.getAsLong() + retryIntervalNanos;
        lastFailure = cause.toString();
        if (!down) {
            down = true;
            log.warn(
                    "redis unavailable, switching to in-process fallback (capability={}): {}",
                    capability,
                    cause.toString());
        }
    }

    private synchronized void markUp() {
        if (down) {
            down = false;
            log.info("redis recovered, switching back from in-process fallback");
        }
    }

    private static Object invoke(Method method, Object target, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }
}
