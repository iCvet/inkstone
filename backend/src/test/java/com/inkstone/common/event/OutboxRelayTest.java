package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.config.RabbitConnectionRecovery;
import com.inkstone.common.config.RabbitConnectionRecovery.Access;
import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataAccessResourceFailureException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/** 投递器（architecture.md 3.9.2、6.3，TL-A06）。 */
class OutboxRelayTest {

    private static final LocalDateTime NOW = LocalDateTime.parse("2026-11-21T14:35:12");

    private final OutboxEventStore store = mock(OutboxEventStore.class);
    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final RabbitConnectionRecovery recovery = mock(RabbitConnectionRecovery.class);
    private final JsonMapper jsonMapper = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();
    private final OutboxRelay relay = new OutboxRelay(store, rabbit, recovery, jsonMapper);

    private final Logger logger = (Logger) LoggerFactory.getLogger(OutboxRelay.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void setUp() {
        logs.start();
        logger.addAppender(logs);
        when(recovery.tryAcquireAttempt()).thenReturn(Access.AVAILABLE);
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(logs);
    }

    @Test
    @DisplayName("architecture.md 3.9.2 发布到 inkstone.events（路由键 = 事件类型），确认后标记已投递；消息为信封 JSON，message_id = 事件 ID")
    void publishesEnvelopeAndMarksSentAfterConfirm() {
        OutboxEvent first = event(1, "order.paid", "{\"order_no\":\"2026112114351201\"}");
        OutboxEvent second = event(2, "refund.requested", "{\"refund_no\":\"TK2026112114351201\"}");
        when(store.lease()).thenReturn(List.of(first, second));
        List<Message> messages = new ArrayList<>();
        doAnswer(invocation -> {
                    messages.add(invocation.getArgument(2));
                    CorrelationData correlation = invocation.getArgument(3);
                    correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
                    return null;
                })
                .when(rabbit)
                .send(eq("inkstone.events"), anyString(), any(Message.class), any(CorrelationData.class));

        relay.runCycle();

        verify(rabbit).send(eq("inkstone.events"), eq("order.paid"), any(Message.class), any(CorrelationData.class));
        verify(rabbit)
                .send(eq("inkstone.events"), eq("refund.requested"), any(Message.class), any(CorrelationData.class));
        verify(store).markSent(first);
        verify(store).markSent(second);
        verify(store, never()).markFailed(any(), anyString());
        verify(recovery).succeeded();

        Message message = messages.get(0);
        assertThat(message.getMessageProperties().getMessageId()).isEqualTo(first.getEventId());
        assertThat(message.getMessageProperties().getType()).isEqualTo("order.paid");
        assertThat(message.getMessageProperties().getContentType()).isEqualTo("application/json");
        assertThat(message.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
        JsonNode envelope = jsonMapper.readTree(new String(message.getBody(), StandardCharsets.UTF_8));
        assertThat(envelope.propertyNames())
                .containsExactlyInAnyOrder(
                        "event_id", "event_type", "occurred_at", "aggregate_type", "aggregate_id", "payload");
        assertThat(envelope.get("event_id").asString()).isEqualTo(first.getEventId());
        assertThat(envelope.get("event_type").asString()).isEqualTo("order.paid");
        assertThat(envelope.get("occurred_at").asString()).startsWith("2026-11-21T14:35:12");
        assertThat(envelope.get("occurred_at").asString()).endsWith("+08:00");
        assertThat(envelope.get("aggregate_type").asString()).isEqualTo("ORDER");
        assertThat(envelope.get("aggregate_id").asLong()).isEqualTo(1L);
        assertThat(envelope.get("payload").get("order_no").asString()).isEqualTo("2026112114351201");
    }

    @Test
    @DisplayName("TL-A06 RabbitMQ 不可用：本批不再逐条尝试，全部按退避留待重试；交给连接恢复记日志，投递器自身不记 WARN / ERROR")
    void connectionFailureKeepsBatchPending() {
        OutboxEvent first = event(1, "order.paid", "{}");
        OutboxEvent second = event(2, "order.shipped", "{}");
        when(store.lease()).thenReturn(List.of(first, second));
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        relay.runCycle();

        verify(rabbit, times(1)).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        verify(store).markFailed(eq(first), startsWith("org.springframework.amqp.AmqpConnectException"));
        verify(store).markFailed(eq(second), startsWith("org.springframework.amqp.AmqpConnectException"));
        verify(store, never()).markSent(any());
        verify(recovery).failed(any(AmqpConnectException.class));
        verify(recovery, never()).succeeded();
        assertThat(logs.list).noneMatch(e -> e.getLevel().isGreaterOrEqual(Level.WARN));
    }

    @Test
    @DisplayName("architecture.md 3.9.2 未确认（nack）或被退回（无队列可路由）的消息不算投递成功，按退避重试")
    void nackAndReturnedAreFailures() {
        OutboxEvent acked = event(1, "order.paid", "{}");
        OutboxEvent nacked = event(2, "order.paid", "{}");
        OutboxEvent returned = event(3, "order.paid", "{}");
        when(store.lease()).thenReturn(List.of(acked, nacked, returned));
        doAnswer(invocation -> {
                    CorrelationData correlation = invocation.getArgument(3);
                    String id = correlation.getId();
                    if (id.equals(nacked.getEventId())) {
                        correlation.getFuture().complete(new CorrelationData.Confirm(false, "internal error"));
                        return null;
                    }
                    if (id.equals(returned.getEventId())) {
                        correlation.setReturned(new ReturnedMessage(
                                invocation.getArgument(2), 312, "NO_ROUTE", "inkstone.events", "x"));
                    }
                    correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
                    return null;
                })
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        relay.runCycle();

        verify(store).markSent(acked);
        verify(store).markFailed(nacked, "publish nacked: internal error");
        verify(store).markFailed(returned, "publish returned: 312 NO_ROUTE");
        verify(recovery).succeeded();
        verify(recovery, never()).failed(any());
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.WARN).hasSize(2);
    }

    @Test
    @DisplayName("CR-T-007 问题 3 连接正常而整批未确认（nack / 被退回）：不进入连接退避、不记 unavailable / recovered，事件按自身退避；"
            + "同一事件类型与原因只首次 WARN，该类型再有事件确认后重新计")
    void wholeBatchUnconfirmedDoesNotEnterConnectionBackoff() {
        OutboxEvent first = event(1, "order.paid", "{}");
        OutboxEvent second = event(2, "order.paid", "{}");
        OutboxEvent third = event(3, "order.paid", "{}");
        OutboxEvent fourth = event(4, "order.paid", "{}");
        when(store.lease())
                .thenReturn(List.of(first))
                .thenReturn(List.of(second))
                .thenReturn(List.of(third))
                .thenReturn(List.of(fourth));
        List<Boolean> acks = new ArrayList<>(List.of(false, false, true, false));
        doAnswer(invocation -> {
                    CorrelationData correlation = invocation.getArgument(3);
                    boolean ack = acks.remove(0);
                    correlation.getFuture().complete(new CorrelationData.Confirm(ack, ack ? null : "overloaded"));
                    return null;
                })
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        relay.runCycle();
        relay.runCycle();

        verify(store).markFailed(first, "publish nacked: overloaded");
        verify(store).markFailed(second, "publish nacked: overloaded");
        verify(recovery, never()).failed(any());
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.WARN).hasSize(1);
        assertThat(logs.list.get(0).getFormattedMessage())
                .contains(first.getEventId(), "order.paid", "publish nacked: overloaded")
                .doesNotContain("unavailable");

        relay.runCycle();
        relay.runCycle();

        verify(store).markSent(third);
        verify(store).markFailed(fourth, "publish nacked: overloaded");
        verify(recovery, never()).failed(any());
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.WARN).hasSize(2);
        assertThat(logs.list).noneMatch(e -> e.getLevel() == Level.INFO || e.getLevel() == Level.ERROR);
    }

    @Test
    @DisplayName("CR-T-007 建议 5 单个事件无法转换为消息：只记为该事件的失败（写入原因），其余事件照常发布，不进入连接退避")
    void conversionFailureAffectsOnlyThatEvent() {
        OutboxEvent broken = event(1, "order.paid", "{not json");
        OutboxEvent fine = event(2, "order.paid", "{}");
        when(store.lease()).thenReturn(List.of(broken, fine));
        doAnswer(invocation -> {
                    CorrelationData correlation = invocation.getArgument(3);
                    correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
                    return null;
                })
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        relay.runCycle();

        verify(store).markFailed(eq(broken), startsWith("message conversion failed: "));
        verify(store).markSent(fine);
        verify(rabbit, times(1)).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        verify(recovery, never()).failed(any());
    }

    @Test
    @DisplayName("architecture.md 6.3 RabbitMQ 退避期间：投递周期跳过，不取批、不连接")
    void skipsWhileRecoveryBackingOff() {
        when(recovery.tryAcquireAttempt()).thenReturn(Access.DENIED);

        relay.runCycle();

        verifyNoInteractions(store, rabbit);
        verify(recovery, never()).failed(any());
        verify(recovery, never()).succeeded();
    }

    @Test
    @DisplayName("architecture.md 6.3 占用到期的恢复尝试：先探测连接，失败（含非 AMQP 异常）则报告并不取批；成功则记恢复后照常取批")
    void probesConnectionBeforeLeasingWhileDown() {
        when(recovery.tryAcquireAttempt()).thenReturn(Access.RECOVERY_ATTEMPT);
        when(rabbit.execute(any()))
                .thenThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .thenThrow(new IllegalStateException("unexpected"));

        relay.runCycle();
        relay.runCycle();

        verify(recovery).failed(any(AmqpConnectException.class));
        verify(recovery).failed(any(IllegalStateException.class));
        verifyNoInteractions(store);

        doReturn(null).when(rabbit).execute(any());
        when(store.lease()).thenReturn(List.of());

        relay.runCycle();

        verify(recovery).succeeded();
        verify(store).lease();
    }

    @Test
    @DisplayName("整批 100 条都投递成功时继续取下一批，直到取不满")
    void drainsBacklogInBatches() {
        List<OutboxEvent> full = IntStream.rangeClosed(1, OutboxEventStore.BATCH_SIZE)
                .mapToObj(i -> event(i, "order.paid", "{}"))
                .toList();
        when(store.lease())
                .thenReturn(full)
                .thenReturn(List.of(event(101, "order.paid", "{}")))
                .thenReturn(List.of());
        doAnswer(invocation -> {
                    CorrelationData correlation = invocation.getArgument(3);
                    correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
                    return null;
                })
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        relay.runCycle();

        verify(store, times(2)).lease();
        verify(store, times(OutboxEventStore.BATCH_SIZE + 1)).markSent(any());
    }

    @Test
    @DisplayName("architecture.md 6.3 投递周期自身失败（如数据库不可用）：连续失败只记 1 条 WARN，恢复记 1 条 INFO")
    void cycleFailureLoggedOnce() {
        when(store.lease())
                .thenThrow(new DataAccessResourceFailureException("db down"))
                .thenThrow(new DataAccessResourceFailureException("db down"))
                .thenThrow(new DataAccessResourceFailureException("db down"))
                .thenReturn(List.of());

        for (int i = 0; i < 4; i++) {
            relay.runCycle();
        }

        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.WARN).hasSize(1);
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.INFO).hasSize(1);
        assertThat(logs.list).noneMatch(e -> e.getLevel() == Level.ERROR);
    }

    @Test
    @DisplayName("database.md 4.51 失败重试间隔：1、2、4、8… 秒指数退避，上限 5 分钟，无次数上限")
    void retryDelayBacksOffExponentiallyUpToFiveMinutes() {
        assertThat(IntStream.rangeClosed(1, 11)
                        .mapToObj(OutboxEventStore::retryDelay)
                        .map(Duration::toSeconds)
                        .toList())
                .containsExactly(1L, 2L, 4L, 8L, 16L, 32L, 64L, 128L, 256L, 300L, 300L);
        assertThat(OutboxEventStore.retryDelay(10_000)).isEqualTo(Duration.ofMinutes(5));
    }

    @Test
    @DisplayName("未启动（或已停止）时提交后触发不执行投递，留给下次扫描")
    void triggerIgnoredWhenNotRunning() {
        relay.trigger();

        verifyNoInteractions(store, rabbit);
        assertThat(relay.isRunning()).isFalse();
    }

    private static OutboxEvent event(long id, String type, String payload) {
        OutboxEvent event = OutboxEvent.pending(
                "00000000-0000-4000-8000-" + String.format("%012d", id),
                EventType.ORDER_PAID,
                EventAggregateType.ORDER,
                id,
                payload,
                NOW);
        event.setId(id);
        event.setEventType(type);
        return event;
    }
}
