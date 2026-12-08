package com.inkstone.common.redis;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** {@link PresenceRegistry} 的进程内降级实现（单实例部署无损失）。 */
public class LocalPresenceRegistry implements PresenceRegistry {

    private final LongSupplier nanoTime;
    private final Map<String, Map<String, Long>> entries = new ConcurrentHashMap<>();

    public LocalPresenceRegistry() {
        this(System::nanoTime);
    }

    LocalPresenceRegistry(LongSupplier nanoTime) {
        this.nanoTime = nanoTime;
    }

    @Override
    public void heartbeat(String key, String connectionId, Duration ttl) {
        if (ttl.isNegative() || ttl.isZero()) {
            throw new IllegalArgumentException("ttl must be positive");
        }
        upsert(key, connectionId, ttl.toNanos());
    }

    @Override
    public void leave(String key, String connectionId, Duration grace) {
        upsert(key, connectionId, Math.max(0, grace.toNanos()));
    }

    @Override
    public boolean isPresent(String key) {
        long now = nanoTime.getAsLong();
        Map<String, Long> connections = entries.get(key);
        return connections != null && connections.values().stream().anyMatch(expiresAt -> expiresAt - now > 0);
    }

    private void upsert(String key, String connectionId, long ttlNanos) {
        long now = nanoTime.getAsLong();
        entries.compute(key, (k, connections) -> {
            Map<String, Long> current = connections == null ? new ConcurrentHashMap<>() : connections;
            current.values().removeIf(expiresAt -> expiresAt - now <= 0);
            if (ttlNanos <= 0) {
                current.remove(connectionId);
            } else {
                current.put(connectionId, now + ttlNanos);
            }
            return current.isEmpty() ? null : current;
        });
    }
}
