package com.inkstone.common.config;

import java.util.function.LongSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.BackOffExecution;

/**
 * 应用代码经连接工厂主动访问 RabbitMQ（如事务外发表投递器发布消息）时的恢复节奏与日志口径（architecture.md 6.3「基础设施故障期间的
 * 日志量」）。
 *
 * <p>RabbitMQ 不可用时：首次失败记 1 条 WARN，之后只在退避到期时再试一次连接（间隔取 {@link AmqpConfig#recoveryBackOff()}：5、10、
 * 20、40、60、60… 秒，永不停止），失败只记 DEBUG；任一次访问成功即恢复并记 1 条 INFO，退避从头开始。每次连接尝试都会使 Spring AMQP
 * 连接工厂记一条「Attempting to connect」INFO，按退避尝试才能把这类第三方日志压到每分钟至多 1 次（不调低其日志级别、不过滤）。
 */
public class RabbitConnectionRecovery {

    private static final Logger log = LoggerFactory.getLogger(RabbitConnectionRecovery.class);

    private final BackOff backOff;
    private final LongSupplier nanoTime;

    private boolean down;
    private BackOffExecution execution;
    private long nextAttemptAtNanos;

    public RabbitConnectionRecovery(BackOff backOff) {
        this(backOff, System::nanoTime);
    }

    RabbitConnectionRecovery(BackOff backOff, LongSupplier nanoTime) {
        this.backOff = backOff;
        this.nanoTime = nanoTime;
    }

    /** 现在是否可以访问 RabbitMQ：可用时总是可以；不可用时只在退避间隔到期后可以。 */
    public synchronized boolean attemptAllowed() {
        return !down || nanoTime.getAsLong() - nextAttemptAtNanos >= 0;
    }

    /** 当前是否处于不可用（退避）状态。 */
    public synchronized boolean isDown() {
        return down;
    }

    /** 一次访问失败：首次记 WARN 并开始退避；退避中的再次失败只记 DEBUG，并按下一个间隔推迟下次尝试。 */
    public synchronized void failed(Throwable cause) {
        if (!down) {
            down = true;
            execution = backOff.start();
            log.warn("rabbitmq unavailable, retrying with exponential backoff (5s..60s): {}", cause.toString());
        } else {
            log.debug("rabbitmq still unavailable: {}", cause.toString());
        }
        nextAttemptAtNanos = nanoTime.getAsLong() + execution.nextBackOff() * 1_000_000L;
    }

    /** 一次访问成功：从不可用恢复时记 INFO。 */
    public synchronized void succeeded() {
        if (down) {
            down = false;
            execution = null;
            log.info("rabbitmq recovered");
        }
    }
}
