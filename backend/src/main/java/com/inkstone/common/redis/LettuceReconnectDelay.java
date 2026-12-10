package com.inkstone.common.redis;

import io.lettuce.core.resource.Delay;
import java.time.Duration;

/**
 * Lettuce {@code ConnectionWatchdog} 的重连退避（architecture.md 3.9.4、coding-standards 7.2-8）：第 1 次 5 秒，此后每次翻倍，上限 60 秒，
 * 即 5、10、20、40、60、60… 秒，不限次数。Lettuce 的 {@code Delay.exponential} 按 {@code 2^(attempt-1)} 再截到下限，无法得到该序列，故
 * 自定义。无状态，连接工厂的业务连接与监听容器的订阅连接共用一个实例。
 */
final class LettuceReconnectDelay extends Delay {

    static final Duration INITIAL = Duration.ofSeconds(5);
    static final Duration MAX = Duration.ofSeconds(60);

    /** 第 5 次起 5 × 2^4 = 80 秒已超上限，直接取上限（也避免大次数时移位溢出）。 */
    private static final long CAPPED_FROM_ATTEMPT = 5;

    /**
     * @param attempt 第几次重连，从 1 开始（Lettuce 在重连成功后归零重计）；小于 1 按第 1 次处理
     */
    @Override
    public Duration createDelay(long attempt) {
        if (attempt >= CAPPED_FROM_ATTEMPT) {
            return MAX;
        }
        return INITIAL.multipliedBy(1L << Math.max(0, attempt - 1));
    }
}
