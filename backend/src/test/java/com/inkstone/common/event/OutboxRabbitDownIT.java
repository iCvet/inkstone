package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.Poll;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * RabbitMQ 停止时（coding-standards 8.3-12、architecture.md 6.3，tasks.md T-007 DoD）：业务提交照常成功、事件保持待投递，恢复后补投；
 * 停机期间（≥ 10 个投递周期）本实例应用代码对该故障只记 1 条 WARN、恢复后 1 条 INFO，不记 ERROR。
 *
 * <p>停止的是全部集成测试共用的 RabbitMQ 容器（端口固定，重启后不变）。其他已缓存上下文的投递器各自记自己的日志，这里只统计本上下文
 * 投递线程上 {@code com.inkstone} 的日志。
 */
class OutboxRabbitDownIT extends IntegrationTestBase {

    private static final String BUSINESS_TABLE = "it_outbox_business";

    @Autowired
    private EventPublisher publisher;

    @Autowired
    private OutboxRelay relay;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private AmqpAdmin amqpAdmin;

    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private String testQueue;

    record TestPayload(String orderNo) {}

    @BeforeEach
    void setUp() {
        testQueue = "it.outbox.down." + UUID.randomUUID();
        Queue queue = new Queue(testQueue, true, false, false);
        amqpAdmin.declareQueue(queue);
        amqpAdmin.declareBinding(BindingBuilder.bind(queue)
                .to(new TopicExchange(EventTopology.EXCHANGE))
                .with(EventType.ORDER_SHIPPED.code()));
        jdbc.execute("CREATE TABLE IF NOT EXISTS " + BUSINESS_TABLE
                + " (id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, note VARCHAR(32) NOT NULL)");
        logs.start();
        root.addAppender(logs);
    }

    @AfterEach
    void tearDown() {
        root.detachAppender(logs);
        startRabbitMq();
        Poll.until(Duration.ofSeconds(60), "rabbitmq back", () -> {
            try {
                amqpAdmin.deleteQueue(testQueue);
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        });
        jdbc.execute("DROP TABLE IF EXISTS " + BUSINESS_TABLE);
    }

    @Test
    @DisplayName("coding-standards 8.3-12 RabbitMQ 停止：业务提交成功、事件保持待投递，恢复后补投；停机期间只记 1 条 WARN、恢复 1 条 INFO")
    void businessCommitsWhileRabbitDownAndEventIsDeliveredAfterRecovery() throws Exception {
        long aggregateId = OutboxIT.uniqueAggregateId();
        stopRabbitMq();

        transactionTemplate.executeWithoutResult(status -> {
            jdbc.update("INSERT INTO " + BUSINESS_TABLE + " (note) VALUES (?)", "shipped-" + aggregateId);
            publisher.publish(
                    EventType.ORDER_SHIPPED,
                    EventAggregateType.ORDER,
                    aggregateId,
                    new TestPayload("O-" + aggregateId));
        });
        assertThat(jdbc.queryForObject(
                        "SELECT COUNT(*) FROM " + BUSINESS_TABLE + " WHERE note = ?",
                        Integer.class,
                        "shipped-" + aggregateId))
                .isEqualTo(1);
        String eventId = jdbc.queryForObject(
                "SELECT event_id FROM sys_outbox_event WHERE aggregate_type = 'ORDER' AND aggregate_id = ?",
                String.class,
                aggregateId);

        // ≥ 10 个投递周期（每 1 秒）
        Poll.until(
                Duration.ofSeconds(30),
                "relay noticed the outage",
                () -> !relayLogs(Level.WARN).isEmpty());
        Thread.sleep(OutboxRelay.INTERVAL.multipliedBy(11).toMillis());
        assertThat(status(eventId)).isEqualTo(OutboxEvent.PENDING);
        assertThat(relayLogs(Level.WARN)).hasSize(1);
        assertThat(relayLogs(Level.ERROR)).isEmpty();

        startRabbitMq();
        Poll.until(Duration.ofSeconds(150), "event delivered after recovery", () -> "SENT".equals(status(eventId)));
        Poll.until(
                Duration.ofSeconds(150),
                "relay logged recovery",
                () -> !relayLogs(Level.INFO).isEmpty());

        assertThat(relayLogs(Level.WARN)).hasSize(1);
        assertThat(relayLogs(Level.INFO))
                .singleElement()
                .extracting(ILoggingEvent::getFormattedMessage)
                .isEqualTo("rabbitmq recovered");
        assertThat(relayLogs(Level.ERROR)).isEmpty();
        Message message = rabbitTemplate.receive(testQueue, 10_000);
        assertThat(message).isNotNull();
        assertThat(message.getMessageProperties().getMessageId()).isEqualTo(eventId);
    }

    /** 本上下文投递线程上应用代码（{@code com.inkstone}）的日志。 */
    private List<ILoggingEvent> relayLogs(Level level) {
        return logs.list.stream()
                .filter(e -> e.getThreadName().equals(relay.threadName()))
                .filter(e -> e.getLoggerName().startsWith("com.inkstone"))
                .filter(e -> e.getLevel() == level)
                .toList();
    }

    private String status(String eventId) {
        return jdbc.queryForObject("SELECT status FROM sys_outbox_event WHERE event_id = ?", String.class, eventId);
    }
}
