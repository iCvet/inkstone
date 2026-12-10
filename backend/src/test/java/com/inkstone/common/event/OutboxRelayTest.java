package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import com.inkstone.support.Latches;
import com.inkstone.support.Poll;
import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.util.backoff.BackOff;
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
        verify(recovery).succeeded(Access.AVAILABLE);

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
        verify(recovery).failed(eq(Access.AVAILABLE), any(AmqpConnectException.class));
        verify(recovery, never()).succeeded(any());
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
                        correlation.getFuture().complete(new CorrelationData.Confirm(false, null));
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
        verify(store).markFailed(nacked, "publish nacked");
        verify(store).markFailed(returned, "publish returned: 312 NO_ROUTE");
        verify(recovery).succeeded(Access.AVAILABLE);
        verify(recovery, never()).failed(any(), any());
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
                    correlation.getFuture().complete(new CorrelationData.Confirm(ack, null));
                    return null;
                })
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        relay.runCycle();
        relay.runCycle();

        verify(store).markFailed(first, "publish nacked");
        verify(store).markFailed(second, "publish nacked");
        // CR-T-007 R2-1：整批未确认不向连接恢复报告任何结果
        verify(recovery, never()).failed(any(), any());
        verify(recovery, never()).succeeded(any());
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.WARN).hasSize(1);
        assertThat(logs.list.get(0).getFormattedMessage())
                .contains(first.getEventId(), "order.paid", "publish nacked")
                .doesNotContain("unavailable");

        relay.runCycle();
        relay.runCycle();

        verify(store).markSent(third);
        verify(store).markFailed(fourth, "publish nacked");
        verify(recovery, never()).failed(any(), any());
        verify(recovery).succeeded(Access.AVAILABLE);
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.WARN).hasSize(2);
        assertThat(logs.list).noneMatch(e -> e.getLevel() == Level.INFO || e.getLevel() == Level.ERROR);
    }

    @Test
    @DisplayName("CR-T-007 R2-1 在途消息因通道 / 连接关闭被 nack（带关闭原因）：按连接故障报告给连接恢复，投递器只记 DEBUG")
    void inFlightNackByChannelShutdownIsConnectionFailure() {
        OutboxEvent first = event(1, "order.paid", "{}");
        OutboxEvent second = event(2, "order.paid", "{}");
        when(store.lease()).thenReturn(List.of(first, second));
        String shutdown = "connection error; protocol method: #method<connection.close>(reply-code=320, "
                + "reply-text=CONNECTION_FORCED - broker forced connection closure with reason 'shutdown', class-id=0, "
                + "method-id=0)";
        doAnswer(invocation -> {
                    CorrelationData correlation = invocation.getArgument(3);
                    correlation.getFuture().complete(new CorrelationData.Confirm(false, shutdown));
                    return null;
                })
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

        relay.runCycle();

        ArgumentCaptor<Throwable> cause = ArgumentCaptor.forClass(Throwable.class);
        verify(recovery).failed(eq(Access.AVAILABLE), cause.capture());
        assertThat(cause.getValue()).hasMessageContaining("CONNECTION_FORCED");
        verify(recovery, never()).succeeded(any());
        verify(store).markFailed(first, "publish nacked: " + shutdown);
        verify(store).markFailed(second, "publish nacked: " + shutdown);
        assertThat(logs.list).noneMatch(e -> e.getLevel().isGreaterOrEqual(Level.WARN));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "Channel closed by application")
    @DisplayName("CR-T-007 R2-1 故障边界：健康检查已判定不可用并占用了恢复尝试，投递器的在途整批随后被 nack（broker nack / 通道关闭）——"
            + "仍为不可用、占用不被释放、不记 recovered，同一故障只 1 条 WARN")
    void inFlightBatchDoesNotFakeRecoveryAtOutageBoundary(String nackReason) {
        BackOff immediate = () -> () -> 0L;
        RabbitConnectionRecovery shared = new RabbitConnectionRecovery(immediate);
        OutboxRelay boundaryRelay = new OutboxRelay(store, rabbit, shared, jsonMapper);
        Logger recoveryLogger = (Logger) LoggerFactory.getLogger(RabbitConnectionRecovery.class);
        ListAppender<ILoggingEvent> recoveryLogs = new ListAppender<>();
        recoveryLogs.start();
        recoveryLogger.addAppender(recoveryLogs);
        try {
            when(store.lease()).thenReturn(List.of(event(1, "order.paid", "{}"), event(2, "order.paid", "{}")));
            doAnswer(invocation -> {
                        // 消息在途时：健康检查发现 broker 中断（进入不可用），并在退避到期时占用了恢复尝试
                        if (!shared.isDown()) {
                            shared.failed(Access.AVAILABLE, new ConnectException("Connection refused"));
                            assertThat(shared.tryAcquireAttempt()).isEqualTo(Access.RECOVERY_ATTEMPT);
                        }
                        CorrelationData correlation = invocation.getArgument(3);
                        correlation.getFuture().complete(new CorrelationData.Confirm(false, nackReason));
                        return null;
                    })
                    .when(rabbit)
                    .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));

            assertThat(boundaryRelay.relayBatch()).isZero();

            assertThat(shared.isDown()).isTrue();
            assertThat(shared.tryAcquireAttempt())
                    .as("health check still holds the attempt")
                    .isEqualTo(Access.DENIED);
            assertThat(recoveryLogs.list)
                    .filteredOn(e -> e.getLevel() == Level.WARN)
                    .hasSize(1);
            assertThat(recoveryLogs.list).noneMatch(e -> e.getLevel() == Level.INFO);
        } finally {
            recoveryLogger.detachAppender(recoveryLogs);
        }
    }

    @Test
    @DisplayName("CR-T-007 R2-2 WARN 按「事件类型 + 原因类别」节流：原因文本不同（如各自的转换异常）也只记 1 条 WARN，完整原因写入 last_error")
    void rejectionWarnThrottledByCategory() {
        OutboxEvent first = event(1, "order.paid", "{broken");
        OutboxEvent second = event(2, "order.paid", "[also broken");
        when(store.lease()).thenReturn(List.of(first, second));

        relay.runCycle();

        verify(store).markFailed(eq(first), startsWith("message conversion failed: "));
        verify(store).markFailed(eq(second), startsWith("message conversion failed: "));
        assertThat(logs.list).filteredOn(e -> e.getLevel() == Level.WARN).hasSize(1);
        verify(recovery, never()).failed(any(), any());
        verify(recovery, never()).succeeded(any());
    }

    @Test
    @DisplayName("CR-T-007 R2-4 投递器的恢复探测抛 Error：照常抛出，但占用已报告失败释放（finally 兜底）")
    void errorDuringProbeStillReportsFailure() {
        when(recovery.tryAcquireAttempt()).thenReturn(Access.RECOVERY_ATTEMPT);
        when(rabbit.execute(any())).thenThrow(new NoClassDefFoundError("com/rabbitmq/client/Missing"));

        assertThatThrownBy(relay::relayBatch).isInstanceOf(NoClassDefFoundError.class);

        verify(recovery).failed(eq(Access.RECOVERY_ATTEMPT), any(IllegalStateException.class));
        verifyNoInteractions(store);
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
        verify(recovery, never()).failed(any(), any());
    }

    @Test
    @DisplayName("architecture.md 6.3 RabbitMQ 退避期间：投递周期跳过，不取批、不连接")
    void skipsWhileRecoveryBackingOff() {
        when(recovery.tryAcquireAttempt()).thenReturn(Access.DENIED);

        relay.runCycle();

        verifyNoInteractions(store, rabbit);
        verify(recovery, never()).failed(any(), any());
        verify(recovery, never()).succeeded(any());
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

        verify(recovery).failed(eq(Access.RECOVERY_ATTEMPT), any(AmqpConnectException.class));
        verify(recovery).failed(eq(Access.RECOVERY_ATTEMPT), any(IllegalStateException.class));
        verifyNoInteractions(store);

        doReturn(null).when(rabbit).execute(any());
        when(store.lease()).thenReturn(List.of());

        relay.runCycle();

        verify(recovery).succeeded(Access.RECOVERY_ATTEMPT);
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
    @DisplayName("CR-T-009 R2-2 线程被中断（停止中）时整批成功也不再取下一批")
    void interruptStopsBeforeNextBatch() {
        List<OutboxEvent> full = IntStream.rangeClosed(1, OutboxEventStore.BATCH_SIZE)
                .mapToObj(i -> event(i, "order.paid", "{}"))
                .toList();
        when(store.lease()).thenReturn(full, List.of());
        doAnswer(invocation -> {
                    CorrelationData correlation = invocation.getArgument(3);
                    correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
                    return null;
                })
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        doAnswer(invocation -> {
                    Thread.currentThread().interrupt();
                    return null;
                })
                .when(store)
                .markSent(full.getLast());

        try {
            relay.runCycle();
        } finally {
            Thread.interrupted();
        }

        verify(store, times(1)).lease();
        verify(store, times(OutboxEventStore.BATCH_SIZE)).markSent(any());
    }

    @Test
    @DisplayName("CR-T-009 R2-2 停止等待超时（替身阻塞）后再启动：旧线程结束前新线程不投递，任一时刻只有一个线程在投递；旧线程结束后正常运行")
    void restartAfterStopTimeoutNeverRunsTwoRelays() throws Exception {
        CountDownLatch blocked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger leases = new AtomicInteger();
        AtomicInteger active = new AtomicInteger();
        AtomicInteger maxConcurrent = new AtomicInteger();
        when(store.lease()).thenAnswer(invocation -> {
            maxConcurrent.accumulateAndGet(active.incrementAndGet(), Math::max);
            try {
                if (leases.incrementAndGet() == 1) {
                    blocked.countDown();
                    Latches.awaitIgnoringInterrupts(release);
                }
                return List.of();
            } finally {
                active.decrementAndGet();
            }
        });

        relay.start();
        try {
            assertThat(blocked.await(5, TimeUnit.SECONDS)).isTrue();
            assertThat(relay.stopAndAwait(Duration.ofMillis(200))).isFalse();

            relay.start();
            assertThat(relay.isRunning()).isTrue();
            relay.trigger();
            Thread.sleep(1_500);
            assertThat(leases).as("新线程在旧线程结束前不取批").hasValue(1);

            release.countDown();
            Poll.until(Duration.ofSeconds(5), "new relay thread runs after old one finished", () -> leases.get() >= 2);
            assertThat(maxConcurrent).hasValue(1);
        } finally {
            release.countDown();
            assertThat(relay.stopAndAwait(Duration.ofSeconds(5))).isTrue();
        }
    }

    @Test
    @DisplayName("CR-T-133 问题 1 停止超时后再启动、立即再停止：旧线程仍在投递时 stopAndAwait 返回 false（含未启动时），旧线程结束后返回 true")
    void stopAndAwaitWaitsForCycleOfEarlierThread() throws Exception {
        CountDownLatch blocked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        when(store.lease()).thenAnswer(invocation -> {
            blocked.countDown();
            Latches.awaitIgnoringInterrupts(release);
            return List.of();
        });

        relay.start();
        try {
            assertThat(blocked.await(5, TimeUnit.SECONDS)).isTrue();
            assertThat(relay.stopAndAwait(Duration.ofMillis(200))).isFalse();

            relay.start();
            assertThat(relay.stopAndAwait(Duration.ofMillis(200))).isFalse();
            assertThat(relay.isRunning()).isFalse();
            assertThat(relay.stopAndAwait(Duration.ofMillis(200)))
                    .as("未在运行但旧线程仍在投递")
                    .isFalse();

            release.countDown();
            assertThat(relay.stopAndAwait(Duration.ofSeconds(5))).isTrue();
        } finally {
            release.countDown();
        }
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
