package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.Poll;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 事务外发表与投递（coding-standards 8.3-12、ADR-015）：真实 MySQL 与 RabbitMQ。测试队列以 {@code #} 绑定到 {@code inkstone.events}，
 * 收到全部事件的副本，按事件 ID 过滤本测试的消息。全部集成测试上下文共用数据库与 RabbitMQ，每个上下文各有一个投递器（即多实例），
 * 断言不依赖由哪个实例投递。
 */
class OutboxIT extends IntegrationTestBase {

    private static final Duration DELIVERY_TIMEOUT = Duration.ofSeconds(30);
    private static final String EFFECT_TABLE = "it_outbox_effect";
    private static final String EFFECT_INDEX = "uk_it_outbox_effect_event_id";

    @Autowired
    private EventPublisher publisher;

    @Autowired
    private OutboxEventStore store;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private AmqpAdmin amqpAdmin;

    @Autowired
    private JsonMapper jsonMapper;

    private String testQueue;

    record TestPayload(String orderNo, long buyerId) {}

    @BeforeEach
    void setUp() {
        testQueue = "it.outbox." + UUID.randomUUID();
        Queue queue = new Queue(testQueue, true, false, false);
        amqpAdmin.declareQueue(queue);
        amqpAdmin.declareBinding(BindingBuilder.bind(queue)
                .to(new TopicExchange(EventTopology.EXCHANGE))
                .with("#"));
        jdbc.execute("CREATE TABLE IF NOT EXISTS " + EFFECT_TABLE + " (event_id CHAR(36) NOT NULL, " + "UNIQUE KEY "
                + EFFECT_INDEX + " (event_id))");
    }

    @AfterEach
    void tearDown() {
        amqpAdmin.deleteQueue(testQueue);
        jdbc.execute("DROP TABLE IF EXISTS " + EFFECT_TABLE);
    }

    @Test
    @DisplayName("coding-standards 8.3-12 业务事务回滚：事务外发表中没有事件")
    void rollbackLeavesNoEvent() {
        long aggregateId = uniqueAggregateId();

        transactionTemplate.executeWithoutResult(status -> {
            publisher.publish(EventType.ORDER_PAID, EventAggregateType.ORDER, aggregateId, new TestPayload("R1", 1));
            status.setRollbackOnly();
        });

        assertThat(countEvents(aggregateId)).isZero();
    }

    @Test
    @DisplayName("coding-standards 8.3-12 提交后被投递：标记一次已投递，交换机按事件类型路由到消费方队列，信封字段完整")
    void committedEventIsDeliveredAndMarkedSentOnce() {
        long aggregateId = uniqueAggregateId();
        long noticeBefore = noticeMessageCount();
        String eventId = publishCommitted(aggregateId);

        Poll.until(DELIVERY_TIMEOUT, "event marked SENT", () -> "SENT".equals(status(eventId)));
        Map<String, Object> row = jdbc.queryForMap(
                "SELECT status, sent_at, attempt_count FROM sys_outbox_event WHERE event_id = ?", eventId);
        assertThat(row.get("sent_at")).isNotNull();
        assertThat((Integer) row.get("attempt_count")).isPositive();
        // 再次确认（如租约过期后的重复发布）不会重复标记
        OutboxEvent probe = new OutboxEvent();
        probe.setId(jdbc.queryForObject("SELECT id FROM sys_outbox_event WHERE event_id = ?", Long.class, eventId));
        probe.setAttemptCount(1);
        assertThat(store.markSent(probe)).isFalse();

        List<Message> received = receiveAll(eventId, Duration.ofSeconds(3));
        assertThat(received).hasSize(1);
        JsonNode envelope = jsonMapper.readTree(new String(received.get(0).getBody(), StandardCharsets.UTF_8));
        assertThat(envelope.get("event_id").asString()).isEqualTo(eventId);
        assertThat(envelope.get("event_type").asString()).isEqualTo("order.paid");
        assertThat(envelope.get("aggregate_type").asString()).isEqualTo("ORDER");
        assertThat(envelope.get("aggregate_id").asLong()).isEqualTo(aggregateId);
        assertThat(envelope.get("occurred_at").asString()).endsWith("+08:00");
        assertThat(envelope.get("payload").get("order_no").asString()).isEqualTo("O-" + aggregateId);
        assertThat(received.get(0).getMessageProperties().getReceivedRoutingKey())
                .isEqualTo("order.paid");

        // 真实路由到消费方队列（database.md 5.19：order.paid → inkstone.notice；该队列暂无消费者，消息只增不减）
        Poll.until(
                Duration.ofSeconds(10),
                "order.paid routed to inkstone.notice",
                () -> noticeMessageCount() > noticeBefore);
        assertThat(amqpAdmin.getQueueInfo(EventTopology.REFUND_QUEUE)).isNotNull();
        assertThat(amqpAdmin.getQueueInfo(EventTopology.KB_EMBEDDING_QUEUE)).isNotNull();
        assertThat(amqpAdmin.getQueueInfo(EventTopology.deadLetterQueue(EventTopology.NOTICE_QUEUE)))
                .isNotNull();
    }

    @Test
    @DisplayName("architecture.md 6.3 积压统计：待投递数量与最早发生时刻（一条汇总查询）")
    void backlogCountsPendingAndOldest() {
        LocalDateTime longAgo = LocalDateTime.parse("2000-01-01T08:00:00");
        // 在回滚的事务内插入：同一连接可见，投递器（其他连接）看不到，不会被取走
        transactionTemplate.executeWithoutResult(tx -> {
            OutboxEventStore.Backlog before = store.backlog();
            // 经 MyBatis 插入（会清空会话缓存，下一次统计重新查询）
            store.insert(OutboxEvent.pending(
                    UUID.randomUUID().toString(),
                    EventType.ORDER_PAID,
                    EventAggregateType.ORDER,
                    uniqueAggregateId(),
                    "{}",
                    longAgo));

            OutboxEventStore.Backlog after = store.backlog();

            assertThat(after.pendingCount()).isEqualTo(before.pendingCount() + 1);
            assertThat(after.oldestOccurredAt()).isEqualTo(longAgo);
            tx.setRollbackOnly();
        });
    }

    @Test
    @DisplayName("coding-standards 8.3-12 同一事件重复投递给消费者：按业务唯一键只产生一次效果")
    void duplicateDeliveryHasSingleEffect() {
        long aggregateId = uniqueAggregateId();
        String eventId = publishCommitted(aggregateId);
        Poll.until(DELIVERY_TIMEOUT, "event marked SENT", () -> "SENT".equals(status(eventId)));
        List<Message> deliveries = new ArrayList<>(receiveAll(eventId, Duration.ofSeconds(2)));

        // 模拟发布确认丢失、租约过期：事件回到待投递并被再次发布
        jdbc.update(
                "UPDATE sys_outbox_event SET status = 'PENDING', sent_at = NULL, next_attempt_at = ? WHERE event_id = ?",
                store.now(),
                eventId);
        Poll.until(DELIVERY_TIMEOUT, "event re-sent", () -> "SENT".equals(status(eventId)));
        deliveries.addAll(receiveAll(eventId, Duration.ofSeconds(2)));
        assertThat(deliveries).hasSize(2);

        List<Boolean> effects = new ArrayList<>();
        for (Message delivery : deliveries) {
            EventEnvelope envelope = jsonMapper.readValue(delivery.getBody(), EventEnvelope.class);
            effects.add(ConsumerIdempotency.insertOnce(
                    EFFECT_INDEX,
                    () -> jdbc.update("INSERT INTO " + EFFECT_TABLE + " (event_id) VALUES (?)", envelope.eventId())));
        }

        assertThat(effects).containsExactly(true, false);
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM " + EFFECT_TABLE + " WHERE event_id = ?", Integer.class, eventId))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("TL-A06 多实例并发取批：租约 + SKIP LOCKED，同一事件不会同时被两个投递器取到")
    void concurrentLeasesAreDisjoint() throws Exception {
        LocalDateTime now = store.now();
        List<String> eventIds = new ArrayList<>();
        transactionTemplate.executeWithoutResult(status -> {
            for (int i = 0; i < 150; i++) {
                OutboxEvent event = OutboxEvent.pending(
                        UUID.randomUUID().toString(),
                        EventType.SETTLEMENT_SETTLED,
                        EventAggregateType.SETTLEMENT,
                        uniqueAggregateId(),
                        "{}",
                        now);
                // 先放到将来，避免运行中的投递器在测试开始前取走
                event.setNextAttemptAt(now.plusHours(1));
                store.insert(event);
                eventIds.add(event.getEventId());
            }
        });
        jdbc.update(
                "UPDATE sys_outbox_event SET next_attempt_at = ? WHERE event_type = 'settlement.settled' "
                        + "AND status = 'PENDING' AND next_attempt_at > ?",
                now.minusSeconds(1),
                now);

        int workers = 4;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<List<String>>> futures = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(workers)) {
            for (int w = 0; w < workers; w++) {
                Callable<List<String>> task = () -> {
                    start.await();
                    List<String> leased = new ArrayList<>();
                    for (int round = 0; round < 3; round++) {
                        store.lease().forEach(e -> leased.add(e.getEventId()));
                    }
                    return leased;
                };
                futures.add(pool.submit(task));
            }
            start.countDown();
            Set<String> seen = new HashSet<>();
            int total = 0;
            for (Future<List<String>> future : futures) {
                for (String id : future.get()) {
                    total++;
                    assertThat(seen.add(id)).as("event %s leased twice", id).isTrue();
                }
            }
            assertThat(total).isPositive();
        }
        // 租约把下次尝试推后 30 秒：被取走的事件不会立刻被别的实例再次取到
        assertThat(store.lease()).extracting(OutboxEvent::getEventId).doesNotContainAnyElementsOf(eventIds);
    }

    private String publishCommitted(long aggregateId) {
        transactionTemplate.executeWithoutResult(status -> publisher.publish(
                EventType.ORDER_PAID, EventAggregateType.ORDER, aggregateId, new TestPayload("O-" + aggregateId, 1)));
        return jdbc.queryForObject(
                "SELECT event_id FROM sys_outbox_event WHERE aggregate_type = 'ORDER' AND aggregate_id = ?",
                String.class,
                aggregateId);
    }

    private List<Message> receiveAll(String eventId, Duration quietPeriod) {
        List<Message> matched = new ArrayList<>();
        Message message;
        while ((message = rabbitTemplate.receive(testQueue, quietPeriod.toMillis())) != null) {
            if (eventId.equals(message.getMessageProperties().getMessageId())) {
                matched.add(message);
            }
        }
        return matched;
    }

    private long noticeMessageCount() {
        return amqpAdmin.getQueueInfo(EventTopology.NOTICE_QUEUE).getMessageCount();
    }

    private String status(String eventId) {
        return jdbc.queryForObject("SELECT status FROM sys_outbox_event WHERE event_id = ?", String.class, eventId);
    }

    private int countEvents(long aggregateId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys_outbox_event WHERE aggregate_id = ?", Integer.class, aggregateId);
    }

    static long uniqueAggregateId() {
        return ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
    }
}
