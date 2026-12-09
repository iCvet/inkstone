package com.inkstone.common.event;

import com.inkstone.common.config.RabbitConnectionRecovery;
import com.inkstone.common.time.BeijingTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * 事务外发表投递器（architecture.md 3.9.2、5.5，ADR-015，TL-A06）：每 1 秒扫描一次，事务提交后另立即触发一次，二者走同一路径——
 * 租约取批（{@link OutboxEventStore#lease()}）→ 事务外发布到 {@code inkstone.events} 并等待发布确认 → 确认的条件更新为已投递，其余按
 * 指数退避留待重试。每个实例一个投递线程；多实例靠租约与 {@code SKIP LOCKED} 互不重复取批，租约过期后的重复发布由消费者幂等吸收。
 *
 * <p>日志口径（architecture.md 6.3）：RabbitMQ 不可用由 {@link RabbitConnectionRecovery} 只记 1 条 WARN、恢复记 1 条 INFO，并按 5→60
 * 秒退避决定何时再试连接；其间的扫描周期直接跳过、单个事件的失败只记 DEBUG（事件照常按退避更新 {@code next_attempt_at}）。
 */
@Component
public class OutboxRelay implements SmartLifecycle {

    /** 扫描周期。 */
    static final Duration INTERVAL = Duration.ofSeconds(1);

    /** 一批消息等待发布确认的总时长；远小于 30 秒租约。 */
    static final Duration CONFIRM_TIMEOUT = Duration.ofSeconds(10);

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final AtomicInteger THREAD_SEQUENCE = new AtomicInteger();

    private final OutboxEventStore store;
    private final RabbitTemplate rabbitTemplate;
    private final RabbitConnectionRecovery recovery;
    private final JsonMapper jsonMapper;
    private final String threadName = "outbox-relay-" + THREAD_SEQUENCE.incrementAndGet();
    private final AtomicBoolean triggered = new AtomicBoolean();

    private volatile ScheduledExecutorService executor;

    /** 投递周期本身失败（如数据库不可用）；只在投递线程中读写。 */
    private boolean cycleFailing;

    public OutboxRelay(
            OutboxEventStore store,
            RabbitTemplate rabbitTemplate,
            RabbitConnectionRecovery recovery,
            JsonMapper jsonMapper) {
        this.store = store;
        this.rabbitTemplate = rabbitTemplate;
        this.recovery = recovery;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public synchronized void start() {
        if (executor != null) {
            return;
        }
        ScheduledThreadPoolExecutor pool = new ScheduledThreadPoolExecutor(1, runnable -> {
            Thread thread = new Thread(runnable, threadName);
            thread.setDaemon(true);
            return thread;
        });
        pool.scheduleWithFixedDelay(this::runCycle, INTERVAL.toMillis(), INTERVAL.toMillis(), TimeUnit.MILLISECONDS);
        executor = pool;
    }

    @Override
    public synchronized void stop() {
        ScheduledExecutorService pool = executor;
        if (pool == null) {
            return;
        }
        executor = null;
        pool.shutdownNow();
        try {
            if (!pool.awaitTermination(CONFIRM_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) {
                log.warn("outbox relay did not stop in time");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return executor != null;
    }

    /** 投递线程名（每个实例唯一）。 */
    String threadName() {
        return threadName;
    }

    /** 事务提交后立即投递一次：交给投递线程执行，已有待执行的触发时合并。 */
    void trigger() {
        ScheduledExecutorService pool = executor;
        if (pool == null || !triggered.compareAndSet(false, true)) {
            return;
        }
        try {
            pool.execute(() -> {
                triggered.set(false);
                runCycle();
            });
        } catch (RuntimeException e) {
            // 正在关闭：未投递的事件留待下次启动后的扫描
            triggered.set(false);
        }
    }

    /** 一个投递周期：取批 → 发布 → 落库，整批成功时继续取下一批。异常不得逃逸，否则周期调度会被取消。 */
    void runCycle() {
        try {
            while (relayBatch() == OutboxEventStore.BATCH_SIZE) {
                // 整批成功说明可能还有积压，继续
            }
            if (cycleFailing) {
                cycleFailing = false;
                log.info("outbox relay recovered");
            }
        } catch (RuntimeException e) {
            if (!cycleFailing) {
                cycleFailing = true;
                log.warn("outbox relay cycle failed, events stay pending: {}", e.toString());
            } else {
                log.debug("outbox relay cycle still failing: {}", e.toString());
            }
        }
    }

    /** 投递一批，返回发布成功的事件数。 */
    int relayBatch() {
        if (!recovery.attemptAllowed()) {
            log.debug("rabbitmq unavailable, outbox relay waits for next recovery attempt");
            return 0;
        }
        if (recovery.isDown() && !probe()) {
            return 0;
        }
        List<OutboxEvent> batch = store.lease();
        if (batch.isEmpty()) {
            return 0;
        }
        PublishResult result = publish(batch);
        for (OutboxEvent event : result.confirmed()) {
            store.markSent(event);
        }
        result.failures().forEach((event, error) -> {
            log.debug("outbox event {} ({}) not published: {}", event.getEventId(), event.getEventType(), error);
            store.markFailed(event, error);
        });
        if (!result.confirmed().isEmpty()) {
            recovery.succeeded();
        } else if (result.sendFailure() != null) {
            recovery.failed(result.sendFailure());
        } else {
            recovery.failed(
                    new AmqpException(result.failures().values().iterator().next()));
        }
        return result.confirmed().size();
    }

    /**
     * 不可用期间到了再试的时刻先探测连接（不取批）：恢复与否不取决于是否还有待投递事件——其他实例可能已把积压投完，本实例仍要据此记恢复日志、
     * 回到每秒扫描。
     */
    private boolean probe() {
        try {
            rabbitTemplate.execute(channel -> null);
        } catch (AmqpException e) {
            recovery.failed(e);
            return false;
        }
        recovery.succeeded();
        return true;
    }

    /** 发布并等待确认。 */
    private PublishResult publish(List<OutboxEvent> batch) {
        Map<OutboxEvent, CorrelationData> sent = new LinkedHashMap<>();
        Map<OutboxEvent, String> failures = new LinkedHashMap<>();
        AmqpException sendFailure = null;
        for (OutboxEvent event : batch) {
            if (sendFailure != null) {
                failures.put(event, sendFailure.toString());
                continue;
            }
            CorrelationData correlation = new CorrelationData(event.getEventId());
            try {
                rabbitTemplate.send(EventTopology.EXCHANGE, event.getEventType(), toMessage(event), correlation);
                sent.put(event, correlation);
            } catch (AmqpException e) {
                // 连接不可用：本批其余事件不再尝试
                sendFailure = e;
                failures.put(event, e.toString());
            }
        }
        List<OutboxEvent> confirmed = new ArrayList<>();
        long deadline = System.nanoTime() + CONFIRM_TIMEOUT.toNanos();
        for (Map.Entry<OutboxEvent, CorrelationData> entry : sent.entrySet()) {
            String error = awaitConfirm(entry.getValue(), deadline);
            if (error == null) {
                confirmed.add(entry.getKey());
            } else {
                failures.put(entry.getKey(), error);
            }
        }
        return new PublishResult(confirmed, failures, sendFailure);
    }

    /**
     * 一批的发布结果。
     *
     * @param confirmed 已确认的事件
     * @param failures 未确认的事件及原因
     * @param sendFailure 发送时的连接异常（没有时为 {@code null}）
     */
    private record PublishResult(
            List<OutboxEvent> confirmed, Map<OutboxEvent, String> failures, AmqpException sendFailure) {}

    /** 等待一条消息的发布确认；成功返回 {@code null}，否则返回原因。被退回（无队列可路由）的消息视为失败。 */
    private static String awaitConfirm(CorrelationData correlation, long deadline) {
        CorrelationData.Confirm confirm;
        try {
            confirm = correlation.getFuture().get(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            return "publish confirm timeout";
        } catch (ExecutionException e) {
            return "publish confirm failed: " + e.getCause();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "interrupted while waiting for publish confirm";
        }
        if (!confirm.ack()) {
            return "publish nacked: " + confirm.reason();
        }
        ReturnedMessage returned = correlation.getReturned();
        if (returned != null) {
            return "publish returned: " + returned.getReplyCode() + " " + returned.getReplyText();
        }
        return null;
    }

    private Message toMessage(OutboxEvent event) {
        EventEnvelope envelope = new EventEnvelope(
                event.getEventId(),
                event.getEventType(),
                event.getOccurredAt().atZone(BeijingTime.ZONE).toOffsetDateTime(),
                event.getAggregateType(),
                event.getAggregateId(),
                jsonMapper.readTree(event.getPayload()));
        return MessageBuilder.withBody(jsonMapper.writeValueAsBytes(envelope))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding("UTF-8")
                .setMessageId(event.getEventId())
                .setType(event.getEventType())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .build();
    }
}
