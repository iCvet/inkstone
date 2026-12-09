package com.inkstone.common.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

/**
 * {@code rabbit} 健康指标（architecture.md 6.3「健康检查同样适用」，替换 Boot 自带的 {@code RabbitHealthIndicator}）：与投递器共用
 * {@link RabbitConnectionRecovery} 的故障状态与退避。
 *
 * <ul>
 *   <li>不可用且未到下次尝试时刻（或该次尝试已被投递器占用）：直接报告 DOWN 与最近一次失败的 {@code error}，不连接、不记日志；
 *   <li>其余时刻经 {@link RabbitTemplate} 读取连接的服务端版本（明细 {@code version}），成败报告给 {@link RabbitConnectionRecovery}，
 *       由它统一记首次 WARN 与恢复 INFO。
 * </ul>
 *
 * <p>不继承 {@code AbstractHealthIndicator}（它每次失败都记带堆栈的 WARN）；任何异常都不抛到健康端点，自身至多记 DEBUG。经
 * {@link NonCriticalHealthIndicator} 包装后不可用显示 DEGRADED。
 */
public class RabbitRecoveryHealthIndicator implements HealthIndicator {

    private static final Logger log = LoggerFactory.getLogger(RabbitRecoveryHealthIndicator.class);

    private final RabbitTemplate rabbitTemplate;
    private final RabbitConnectionRecovery recovery;

    public RabbitRecoveryHealthIndicator(RabbitTemplate rabbitTemplate, RabbitConnectionRecovery recovery) {
        this.rabbitTemplate = rabbitTemplate;
        this.recovery = recovery;
    }

    @Override
    public Health health() {
        try {
            RabbitConnectionRecovery.Access access = recovery.tryAcquireAttempt();
            if (access == RabbitConnectionRecovery.Access.DENIED) {
                return down(recovery.lastFailure());
            }
            return probe(access);
        } catch (RuntimeException e) {
            log.debug("rabbit health check failed: {}", e.toString());
            return down(e.toString());
        }
    }

    /** 探测并报告成败；连 {@code Error} 也要报告（{@code finally} 兜底），否则占用的恢复尝试永不释放。 */
    private Health probe(RabbitConnectionRecovery.Access access) {
        boolean reported = false;
        try {
            String version = rabbitTemplate.execute(channel ->
                    String.valueOf(channel.getConnection().getServerProperties().get("version")));
            recovery.succeeded(access);
            reported = true;
            return Health.up().withDetail("version", version).build();
        } catch (RuntimeException e) {
            recovery.failed(access, e);
            reported = true;
            log.debug("rabbit health probe failed: {}", e.toString());
            return down(e.toString());
        } finally {
            if (!reported) {
                recovery.failed(access, new IllegalStateException("rabbit health probe aborted"));
            }
        }
    }

    private static Health down(String error) {
        Health.Builder builder = Health.down();
        if (error != null) {
            builder.withDetail("error", error);
        }
        return builder.build();
    }
}
