package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import java.sql.SQLException;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/** API-397 重置流程的失败处理（真实数据库上的完整流程见 TestSupportIT）。 */
class TestDataResetServiceTest {

    private final TestDataResetGate gate = new TestDataResetGate();
    private final DataSource dataSource = mock(DataSource.class);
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

    @Test
    @DisplayName("API-397 任一步失败即中止，返回 50000 + failed_step（步骤号: 摘要）；仍恢复投递器与后台处理并释放闸门")
    void failsWithStepAndResumes() throws SQLException {
        when(relay.isRunning()).thenReturn(true);
        when(dataSource.getConnection()).thenThrow(new SQLException("connection refused"));

        assertThatThrownBy(() -> service.reset(ResetDataset.DEMO)).isInstanceOfSatisfying(BizException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SYSTEM_ERROR);
            assertThat((String) e.getData().get("failed_step")).startsWith("2: ");
            assertThat((String) e.getData().get("failed_step")).contains("connection refused");
        });

        InOrder order = inOrder(relay, listener);
        order.verify(relay).stop();
        order.verify(listener).pauseForReset();
        order.verify(listener).resumeAfterReset();
        order.verify(relay).start();
        verify(listener, never()).onDataReset();
        verify(redisCleaner, never()).deleteAll();
        assertThat(gate.isResetting()).isFalse();
    }

    @Test
    @DisplayName("第 1 步失败报 failed_step = 1；重置前未运行的投递器不被启动")
    void pauseFailure() {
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

        verify(relay, never()).stop();
        assertThat(gate.isResetting()).as("不释放他人持有的闸门").isTrue();
    }

    @Test
    @DisplayName("错误摘要截断到 200 字符")
    void summaryTruncated() {
        assertThat(TestDataResetService.summary(new IllegalStateException("x".repeat(500))))
                .hasSize(TestDataResetService.FAILURE_SUMMARY_MAX_LENGTH);
    }
}
