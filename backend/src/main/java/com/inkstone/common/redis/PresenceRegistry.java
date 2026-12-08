package com.inkstone.common.redis;

import java.time.Duration;

/**
 * 在线登记（architecture.md 3.7：商家工作台连接 {@code ink:{env}:cs:presence:{shop_id}}，每个连接一项，60 秒过期、心跳续期；
 * 最后一个连接关闭后宽限 30 秒转离线）。一个键下有至少一项未过期即「在线」。Redis 不可用时退化为本实例内存登记。过期按真实时间。
 */
public interface PresenceRegistry {

    /** 登记或续期一个连接，{@code ttl} 后未续期即过期。 */
    void heartbeat(String key, String connectionId, Duration ttl);

    /** 连接关闭：该项改为 {@code grace} 后过期（宽限期内仍算在线）；{@code grace} 为 0 时立即移除。 */
    void leave(String key, String connectionId, Duration grace);

    /** 是否有未过期的连接。 */
    boolean isPresent(String key);
}
