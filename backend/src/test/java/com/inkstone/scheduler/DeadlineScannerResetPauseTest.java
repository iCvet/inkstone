package com.inkstone.scheduler;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeadlineScannerResetPauseTest {

    private final DeadlineScanner scanner = mock(DeadlineScanner.class);
    private final DeadlineScannerResetPause pause = new DeadlineScannerResetPause(scanner);

    @Test
    @DisplayName("API-397 第 1 / 7 步：重置前在周期运行的扫描器停止并等待批次结束，重置后恢复")
    void stopsAndRestartsRunningScanner() {
        when(scanner.isRunning()).thenReturn(true);
        when(scanner.stopAndAwait(DeadlineScannerResetPause.PAUSE_TIMEOUT)).thenReturn(true);

        pause.pauseForReset();
        pause.resumeAfterReset();

        verify(scanner).stopAndAwait(DeadlineScannerResetPause.PAUSE_TIMEOUT);
        verify(scanner).start();
    }

    @Test
    @DisplayName("API-397 第 1 步 (c) 进行中的批次 10 秒内未结束：抛出异常（第 1 步失败），恢复时仍重新启动")
    void failsWhenBatchDoesNotFinish() {
        when(scanner.isRunning()).thenReturn(true);
        when(scanner.stopAndAwait(DeadlineScannerResetPause.PAUSE_TIMEOUT)).thenReturn(false);

        assertThatThrownBy(pause::pauseForReset)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("deadline scanner");
        pause.resumeAfterReset();

        verify(scanner).start();
    }

    @Test
    @DisplayName("自动运行开关关闭（未运行）时重置不启动扫描器")
    void leavesStoppedScannerStopped() {
        when(scanner.isRunning()).thenReturn(false);

        pause.pauseForReset();
        pause.resumeAfterReset();

        verify(scanner, never()).stopAndAwait(DeadlineScannerResetPause.PAUSE_TIMEOUT);
        verify(scanner, never()).start();
    }
}
