package com.inkstone.scheduler;

import com.inkstone.system.port.TestDataResetListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 测试数据重置期间暂停截止扫描器（API-397 第 1 / 7 步，仅 test profile）：只恢复重置前正在周期运行的扫描器（自动运行开关关闭时不启动）。
 */
@Component
@Profile("test")
public class DeadlineScannerResetPause implements TestDataResetListener {

    private final DeadlineScanner scanner;
    private boolean paused;

    public DeadlineScannerResetPause(DeadlineScanner scanner) {
        this.scanner = scanner;
    }

    @Override
    public synchronized void pauseForReset() {
        paused = scanner.isRunning();
        if (paused) {
            scanner.stop();
        }
    }

    @Override
    public synchronized void resumeAfterReset() {
        if (paused) {
            scanner.start();
            paused = false;
        }
    }
}
