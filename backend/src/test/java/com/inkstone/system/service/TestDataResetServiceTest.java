package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.event.EventQueuePurger;
import com.inkstone.common.event.OutboxRelay;
import com.inkstone.common.redis.RedisEnvKeyCleaner;
import com.inkstone.common.web.TestDataResetGate;
import com.inkstone.support.MutableClock;
import com.inkstone.system.domain.ResetDataset;
import com.inkstone.system.port.TestDataResetListener;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/** API-397 重置流程的前置校验与失败处理（真实数据库上的完整流程见 TestSupportIT）。 */
class TestDataResetServiceTest {

    private final TestDataResetGate gate = new TestDataResetGate();
    private final DataSource dataSource = mock(DataSource.class);
    private final Connection connection = mock(Connection.class);
    private final Statement statement = mock(Statement.class);
    private final OutboxRelay relay = mock(OutboxRelay.class);
    private final RedisEnvKeyCleaner redisCleaner = mock(RedisEnvKeyCleaner.class);
    private final EventQueuePurger purger = mock(EventQueuePurger.class);
    private final ParamService paramService = mock(ParamService.class);
    private final TechParamService techParamService = mock(TechParamService.class);
    private final TestDataResetListener listener = mock(TestDataResetListener.class);
    private final TestDataResetService service = new TestDataResetService(
            gate,
            dataSource,
            relay,
            redisCleaner,
            purger,
            paramService,
            techParamService,
            List.of(listener),
            MutableClock.at("2026-11-21T14:35:12"));

    @BeforeEach
    void connectTo() throws SQLException {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);
        when(relay.isRunning()).thenReturn(true);
        when(relay.stopAndAwait(TestDataResetService.PAUSE_TIMEOUT)).thenReturn(true);
        currentDatabase("inkstone_test");
    }

    private void currentDatabase(String name) throws SQLException {
        ResultSet rs = mock(ResultSet.class);
        when(rs.next()).thenReturn(true);
        when(rs.getString(1)).thenReturn(name);
        when(statement.executeQuery("SELECT DATABASE()")).thenReturn(rs);
    }

    @Test
    @DisplayName("API-397 第 1 步 (a) 库名不是 inkstone_test：第 1 步失败，不清表、不删 Redis 键、不暂停；第 7 步照常执行")
    void refusesNonTestDatabase() throws SQLException {
        currentDatabase("inkstone_demo");

        assertThatThrownBy(() -> service.reset(ResetDataset.DEMO))
                .isInstanceOfSatisfying(
                        BizException.class,
                        e -> assertThat(e.getData())
                                .containsEntry(
                                        "failed_step",
                                        "1: IllegalStateException: database is 'inkstone_demo', expected 'inkstone_test'"));

        verify(statement, never()).execute(anyString());
        verify(relay, never()).stopAndAwait(any());
        verify(listener, never()).pauseForReset();
        verify(redisCleaner, never()).deleteAll();
        verify(listener).resumeAfterReset();
        assertThat(gate.isResetting()).isFalse();
    }

    @Test
    @DisplayName("API-397 第 1 步 (b) 在途请求 10 秒内未结束：第 1 步失败（写明在途请求），不清表；第 7 步照常执行")
    void failsWhenInFlightRequestsDoNotFinish() throws Exception {
        TestDataResetGate stuck = mock(TestDataResetGate.class);
        when(stuck.tryEnter()).thenReturn(true);
        when(stuck.awaitIdle(TestDataResetService.PAUSE_TIMEOUT)).thenReturn(false);
        TestDataResetService withStuckGate = new TestDataResetService(
                stuck,
                dataSource,
                relay,
                redisCleaner,
                purger,
                paramService,
                techParamService,
                List.of(listener),
                MutableClock.at("2026-11-21T14:35:12"));

        assertThatThrownBy(() -> withStuckGate.reset(ResetDataset.DEMO))
                .isInstanceOfSatisfying(
                        BizException.class,
                        e -> assertThat((String) e.getData().get("failed_step"))
                                .startsWith("1: ")
                                .contains("in-flight requests"));

        verify(statement, never()).execute(anyString());
        verify(listener).resumeAfterReset();
        verify(stuck).exit();
    }

    @Test
    @DisplayName("API-397 第 1 步 (c) 投递器批次 10 秒内未结束：第 1 步失败（写明投递器），不清表；第 7 步重新启动投递器")
    void failsWhenRelayDoesNotStop() throws SQLException {
        when(relay.stopAndAwait(TestDataResetService.PAUSE_TIMEOUT)).thenReturn(false);

        assertThatThrownBy(() -> service.reset(ResetDataset.DEMO))
                .isInstanceOfSatisfying(
                        BizException.class,
                        e -> assertThat((String) e.getData().get("failed_step"))
                                .startsWith("1: ")
                                .contains("outbox relay"));

        verify(statement, never()).execute(anyString());
        verify(relay).start();
        verify(listener).resumeAfterReset();
    }

    @Test
    @DisplayName("API-397 第 1 步 (b) 等待已通过闸门的在途请求结束后才清表")
    void waitsForInFlightRequests() throws Exception {
        assertThat(gate.tryAcquire()).isTrue();
        CountDownLatch waiting = new CountDownLatch(1);
        Thread request = new Thread(() -> {
            try {
                waiting.await(5, TimeUnit.SECONDS);
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            gate.release();
        });
        request.start();
        doThrow(new IllegalStateException("stop here")).when(listener).pauseForReset();
        waiting.countDown();

        long start = System.nanoTime();
        assertThatThrownBy(() -> service.reset(ResetDataset.DEMO)).isInstanceOf(BizException.class);

        assertThat(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)).isGreaterThanOrEqualTo(150);
        assertThat(gate.inFlight()).isZero();
        request.join();
    }

    @Test
    @DisplayName("API-397 任一步失败即中止，返回 50000 + failed_step（步骤号: 摘要）；仍恢复投递器与后台处理并释放闸门")
    void failsWithStepAndResumes() throws SQLException {
        ResultSet tables = mock(ResultSet.class);
        when(tables.next()).thenReturn(true, false);
        when(tables.getString(1)).thenReturn("shop");
        when(statement.executeQuery(startsWith("SELECT table_name"))).thenReturn(tables);
        when(statement.execute(startsWith("TRUNCATE"))).thenThrow(new SQLException("lock wait timeout"));

        assertThatThrownBy(() -> service.reset(ResetDataset.DEMO)).isInstanceOfSatisfying(BizException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SYSTEM_ERROR);
            assertThat(e.getData()).isEqualTo(Map.of("failed_step", "2: IllegalStateException: lock wait timeout"));
        });

        InOrder order = inOrder(relay, listener);
        order.verify(relay).stopAndAwait(TestDataResetService.PAUSE_TIMEOUT);
        order.verify(listener).pauseForReset();
        order.verify(listener).resumeAfterReset();
        order.verify(relay).start();
        verify(listener, never()).onDataReset();
        verify(redisCleaner, never()).deleteAll();
        assertThat(gate.isResetting()).isFalse();
    }

    @Test
    @DisplayName("监听方暂停失败报 failed_step = 1；重置前未运行的投递器不被启动")
    void pauseFailure() {
        when(relay.isRunning()).thenReturn(false);
        doThrow(new IllegalStateException("scanner busy")).when(listener).pauseForReset();

        assertThatThrownBy(() -> service.reset(ResetDataset.BASE))
                .isInstanceOfSatisfying(
                        BizException.class,
                        e -> assertThat(e.getData())
                                .containsEntry("failed_step", "1: IllegalStateException: scanner busy"));

        verify(relay, never()).start();
        verify(listener).resumeAfterReset();
        assertThat(gate.isResetting()).isFalse();
    }

    @Test
    @DisplayName("API-397 已有重置在进行：50301，不做任何步骤")
    void rejectsConcurrentReset() {
        gate.tryEnter();

        assertThatThrownBy(() -> service.reset(ResetDataset.DEMO))
                .isInstanceOfSatisfying(
                        BizException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SERVICE_UNAVAILABLE));

        verify(relay, never()).stopAndAwait(any());
        assertThat(gate.isResetting()).as("不释放他人持有的闸门").isTrue();
    }

    @Test
    @DisplayName("错误摘要截断到 200 字符")
    void summaryTruncated() {
        assertThat(TestDataResetService.summary(new IllegalStateException("x".repeat(500))))
                .hasSize(TestDataResetService.FAILURE_SUMMARY_MAX_LENGTH);
    }
}
