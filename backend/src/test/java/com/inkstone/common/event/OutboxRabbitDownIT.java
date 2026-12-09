package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.config.RabbitConnectionRecovery;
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
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * RabbitMQ 停止时（coding-standards 8.3-12 / 8.3-13、architecture.md 6.3，tasks.md T-007 DoD）：业务提交照常成功、事件保持待投递，恢复后
 * 补投；停机期间（≥ 10 个投递周期）反复请求 {@code /actuator/health} 为 200、{@code rabbit} DEGRADED，恢复后 UP。
 *
 * <p>日志断言覆盖全部 logger（不只应用代码、不只投递线程）：本实例对该故障只记 1 条 WARN、恢复 1 条 INFO，没有 Boot 健康指标的 WARN，
 * 没有 ERROR；第三方「Attempting to connect」只在退避到期时出现（投递器与健康检查不重复发起）。
 *
 * <p>停止的是全部集成测试共用的 RabbitMQ 容器（端口固定，重启后不变），要求集成测试串行执行。其他已缓存上下文是另外的「实例」，各自的
 * 投递器也会按同一口径记自己的日志；本实例的日志按线程识别：本上下文的投递线程与执行健康请求的测试线程（本测试只对本上下文发请求）。
 */
@AutoConfigureMockMvc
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

    @Autowired
    private MockMvc mockMvc;

    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private String testQueue;
    private String testThread;
    private long stoppedAt;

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
        testThread = Thread.currentThread().getName();
        stopRabbitMq();
        stoppedAt = System.nanoTime();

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

        // ≥ 10 个投递周期（每 1 秒），其间每秒请求一次健康端点（≥ 6 次）
        Poll.until(
                Duration.ofSeconds(30),
                "outage noticed",
                () -> !instanceLogs(Level.WARN, "com.inkstone").isEmpty());
        for (int i = 0; i < 11; i++) {
            mockMvc.perform(get("/actuator/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.components.rabbit.status").value("DEGRADED"))
                    .andExpect(jsonPath("$.components.rabbit.details.error").isString());
            Thread.sleep(OutboxRelay.INTERVAL.toMillis());
        }
        assertThat(eventStatus(eventId)).isEqualTo(OutboxEvent.PENDING);
        assertThat(instanceLogs(Level.WARN, "")).hasSize(1);

        startRabbitMq();
        Poll.until(
                Duration.ofSeconds(150), "event delivered after recovery", () -> "SENT".equals(eventStatus(eventId)));
        Poll.until(Duration.ofSeconds(150), "rabbit health UP after recovery", () -> {
            try {
                mockMvc.perform(get("/actuator/health"))
                        .andExpect(jsonPath("$.components.rabbit.status").value("UP"));
                return true;
            } catch (AssertionError notYet) {
                return false;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        long untilRecoveredSeconds =
                Duration.ofNanos(System.nanoTime() - stoppedAt).toSeconds();

        assertThat(instanceLogs(Level.WARN, ""))
                .singleElement()
                .satisfies(e -> assertThat(e.getLoggerName()).isEqualTo(RabbitConnectionRecovery.class.getName()))
                .extracting(ILoggingEvent::getFormattedMessage)
                .asString()
                .startsWith("rabbitmq unavailable");
        assertThat(instanceLogs(Level.INFO, "com.inkstone"))
                .singleElement()
                .extracting(ILoggingEvent::getFormattedMessage)
                .isEqualTo("rabbitmq recovered");
        assertThat(instanceLogs(Level.ERROR, "")).isEmpty();
        // 任何线程都没有 Boot 健康指标（或其他 Boot 组件）的 WARN / ERROR
        assertThat(snapshot())
                .filteredOn(e -> e.getLevel().isGreaterOrEqual(Level.WARN))
                .noneMatch(e -> e.getLoggerName().startsWith("org.springframework.boot"));
        // 第三方连接尝试只在退避到期时：从停机到恢复实际经过的时间内，至多首次失败 1 次 + 退避到期次数（5、15、35… 秒）+ 恢复后重连 1 次
        assertThat(instanceLogs(Level.INFO, "org.springframework.amqp.rabbit.connection"))
                .filteredOn(e -> e.getFormattedMessage().startsWith("Attempting to connect"))
                .hasSizeLessThanOrEqualTo(2 + backOffAttemptsWithin(untilRecoveredSeconds));
        Message message = rabbitTemplate.receive(testQueue, 10_000);
        assertThat(message).isNotNull();
        assertThat(message.getMessageProperties().getMessageId()).isEqualTo(eventId);
    }

    /** 本实例（本上下文投递线程与测试线程）上指定 logger 前缀的日志。 */
    private List<ILoggingEvent> instanceLogs(Level level, String loggerPrefix) {
        return snapshot().stream()
                .filter(e -> e.getThreadName().equals(relay.threadName())
                        || e.getThreadName().equals(testThread))
                .filter(e -> e.getLoggerName().startsWith(loggerPrefix))
                .filter(e -> e.getLevel() == level)
                .toList();
    }

    private List<ILoggingEvent> snapshot() {
        synchronized (logs) {
            return List.copyOf(logs.list);
        }
    }

    /** 退避 5、10、20、40、60、60… 秒下，{@code seconds} 内到期的尝试次数。 */
    private static int backOffAttemptsWithin(long seconds) {
        int attempts = 0;
        long elapsed = 0;
        long interval = 5;
        while ((elapsed += interval) <= seconds) {
            attempts++;
            interval = Math.min(interval * 2, 60);
        }
        return attempts;
    }

    private String eventStatus(String eventId) {
        return jdbc.queryForObject("SELECT status FROM sys_outbox_event WHERE event_id = ?", String.class, eventId);
    }
}
