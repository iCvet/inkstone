package com.inkstone.common.redis;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** {@link PushBroadcaster} 的进程内实现：直接投给本实例的订阅者；也是 Redis 实现收到消息后的本地分发器。 */
public class LocalPushBroadcaster implements PushBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(LocalPushBroadcaster.class);

    private final Map<String, List<Consumer<String>>> listeners = new ConcurrentHashMap<>();

    @Override
    public void publish(String channel, String message) {
        for (Consumer<String> listener : listeners.getOrDefault(channel, List.of())) {
            try {
                listener.accept(message);
            } catch (RuntimeException e) {
                log.error("push listener failed on channel {}", channel, e);
            }
        }
    }

    boolean hasSubscribers(String channel) {
        return !listeners.getOrDefault(channel, List.of()).isEmpty();
    }

    @Override
    public void subscribe(String channel, Consumer<String> listener) {
        listeners.computeIfAbsent(channel, c -> new CopyOnWriteArrayList<>()).add(listener);
    }
}
