package com.inkstone.scheduler;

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
    @DisplayName("API-397 第 1 / 7 步：重置前在周期运行的扫描器先停止、重置后恢复")
    void stopsAndRestartsRunningScanner() {
        when(scanner.isRunning()).thenReturn(true);

        pause.pauseForReset();
        pause.resumeAfterReset();

        verify(scanner).stop();
        verify(scanner).start();
    }

    @Test
    @DisplayName("自动运行开关关闭（未运行）时重置不启动扫描器")
    void leavesStoppedScannerStopped() {
        when(scanner.isRunning()).thenReturn(false);

        pause.pauseForReset();
        pause.resumeAfterReset();

        verify(scanner, never()).stop();
        verify(scanner, never()).start();
    }
}
