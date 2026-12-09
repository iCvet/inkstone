package com.inkstone.common.config;

import java.util.function.LongSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.BackOffExecution;

/**
 * 应用代码经连接工厂主动访问 RabbitMQ（事务外发表投递器、{@code rabbit} 健康指标）时共用的故障状态、恢复节奏与日志口径
 * （architecture.md 6.3「基础设施故障期间的日志量」及「健康检查同样适用」）。
 *
 * <p>RabbitMQ 不可用时：首次失败记 1 条 WARN，之后只在退避到期时再试一次连接（间隔取 {@link AmqpConfig#recoveryBackOff()}：5、10、
 * 20、40、60、60… 秒，永不停止），失败只记 DEBUG；任一次访问成功即恢复并记 1 条 INFO，退避从头开始。每次连接尝试都会使 Spring AMQP
 * 连接工厂记一条「Attempting to connect」INFO，按退避尝试才能把这类第三方日志压到每分钟至多 1 次（不调低其日志级别、不过滤）。
 *
 * <p>使用者访问 RabbitMQ 前先调用 {@link #tryAcquireAttempt()}。退避到期的那一次尝试只能被一个使用者占用（先到者得到
 * {@link Access#RECOVERY_ATTEMPT}），占用期间其他使用者仍得到 {@link Access#DENIED}；占用者必须以 {@link #succeeded()} 或
 * {@link #failed(Throwable)} 报告该次尝试的成败（包括非 AMQP 的意外异常），否则不会再有恢复尝试。
 */
public class RabbitConnectionRecovery {

    /** {@link #tryAcquireAttempt()} 的结果。 */
    public enum Access {
        /** RabbitMQ 可用：照常访问，结果照常报告。 */
        AVAILABLE,
        /** 不可用且退避已到期，本使用者占用了这一次恢复尝试：先探测连接，并必须报告成败。 */
        RECOVERY_ATTEMPT,
        /** 不可用且未到下次尝试时刻，或这一次尝试已被其他使用者占用：不访问。 */
        DENIED
    }

    private static final Logger log = LoggerFactory.getLogger(RabbitConnectionRecovery.class);

    private final BackOff backOff;
    private final LongSupplier nanoTime;

    private boolean down;
    private boolean attemptInProgress;
    private BackOffExecution execution;
    private long nextAttemptAtNanos;
    private String lastFailure;

    public RabbitConnectionRecovery(BackOff backOff) {
        this(backOff, System::nanoTime);
    }

    RabbitConnectionRecovery(BackOff backOff, LongSupplier nanoTime) {
        this.backOff = backOff;
        this.nanoTime = nanoTime;
    }

    /** 访问 RabbitMQ 前调用：可用时总是放行；不可用时只有退避到期后的第一个调用者占用这次尝试。 */
    public synchronized Access tryAcquireAttempt() {
        if (!down) {
            return Access.AVAILABLE;
        }
        if (attemptInProgress || nanoTime.getAsLong() - nextAttemptAtNanos < 0) {
            return Access.DENIED;
        }
        attemptInProgress = true;
        return Access.RECOVERY_ATTEMPT;
    }

    /** 当前是否处于不可用（退避）状态。 */
    public synchronized boolean isDown() {
        return down;
    }

    /** 一次访问失败：首次记 WARN 并开始退避；退避中的再次失败只记 DEBUG，并按下一个间隔推迟下次尝试。释放占用的尝试。 */
    public synchronized void failed(Throwable cause) {
        attemptInProgress = false;
        lastFailure = cause.toString();
        if (!down) {
            down = true;
            execution = backOff.start();
            log.warn("rabbitmq unavailable, retrying with exponential backoff (5s..60s): {}", lastFailure);
        } else {
            log.debug("rabbitmq still unavailable: {}", lastFailure);
        }
        nextAttemptAtNanos = nanoTime.getAsLong() + execution.nextBackOff() * 1_000_000L;
    }

    /** 一次访问成功：从不可用恢复时记 INFO。释放占用的尝试。 */
    public synchronized void succeeded() {
        attemptInProgress = false;
        if (down) {
            down = false;
            execution = null;
            lastFailure = null;
            log.info("rabbitmq recovered");
        }
    }

    /** 最近一次失败的异常摘要（类名与消息）；可用时为 {@code null}。供健康指标在退避期内报告。 */
    synchronized String lastFailure() {
        return lastFailure;
    }
}
