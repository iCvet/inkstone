package com.inkstone.common.redis;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;

/**
 * {@code redis} 健康指标（architecture.md 6.3「健康检查同样适用」，替换 Boot 自带的 {@code DataRedisHealthIndicator}）：与业务访问共用
 * {@link RedisFailover} 的降级状态与 {@code retry-interval}。
 *
 * <ul>
 *   <li>降级中且未到再试时刻：直接报告 DOWN 与最近一次失败的 {@code error}，不发命令、不记日志；
 *   <li>其余时刻发 {@code PING}（沿用连接工厂的 2 秒命令超时），成败报告给 {@link RedisFailover}（失败即进入降级、成功即切回，与业务
 *       访问效果相同），首次 WARN 与恢复 INFO 由它统一记录。
 * </ul>
 *
 * <p>不继承 {@code AbstractHealthIndicator}（它每次失败都记带堆栈的 WARN）；任何异常都不抛到健康端点，自身至多记 DEBUG。经
 * {@code NonCriticalHealthIndicator} 包装后不可用显示 DEGRADED。
 */
public class RedisFailoverHealthIndicator implements HealthIndicator {

    private static final Logger log = LoggerFactory.getLogger(RedisFailoverHealthIndicator.class);
    private static final String SOURCE = "HealthCheck";

    private final RedisConnectionFactory connectionFactory;
    private final RedisFailover failover;

    public RedisFailoverHealthIndicator(RedisConnectionFactory connectionFactory, RedisFailover failover) {
        this.connectionFactory = connectionFactory;
        this.failover = failover;
    }

    @Override
    public Health health() {
        try {
            if (!failover.redisAttemptDue()) {
                return down(failover.lastFailure());
            }
            return ping();
        } catch (RuntimeException e) {
            log.debug("redis health check failed: {}", e.toString());
            return down(e.toString());
        }
    }

    private Health ping() {
        try (RedisConnection connection = connectionFactory.getConnection()) {
            connection.ping();
        } catch (RuntimeException e) {
            failover.reportProbe(SOURCE, e);
            log.debug("redis health probe failed: {}", e.toString());
            return down(e.toString());
        }
        failover.reportProbe(SOURCE, null);
        return Health.up().build();
    }

    private static Health down(String error) {
        Health.Builder builder = Health.down();
        if (error != null) {
            builder.withDetail("error", error);
        }
        return builder.build();
    }
}
