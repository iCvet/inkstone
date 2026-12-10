package com.inkstone.scheduler;

import com.inkstone.system.port.TestDataResetListener;
import java.time.Duration;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 测试数据重置期间暂停截止扫描器（API-397 第 1 / 7 步，仅 test profile）：暂停时等待进行中的批次结束（最长 10 秒，超时抛出异常即第 1 步
 * 失败）；只恢复重置前正在周期运行的扫描器（自动运行开关关闭时不启动）。
 */
@Component
@Profile("test")
public class DeadlineScannerResetPause implements TestDataResetListener {

    /** api/system.md API-397 第 1 步 (c)：等待进行中的批次最长 10 秒，超时即该步失败。 */
    static final Duration PAUSE_TIMEOUT = Duration.ofSeconds(10);

    private final DeadlineScanner scanner;
    private boolean paused;

    public DeadlineScannerResetPause(DeadlineScanner scanner) {
        this.scanner = scanner;
    }

    @Override
    public synchronized void pauseForReset() {
        paused = scanner.isRunning();
        if (paused && !scanner.stopAndAwait(PAUSE_TIMEOUT)) {
            throw new IllegalStateException(
                    "deadline scanner: running batch did not finish within " + PAUSE_TIMEOUT.toSeconds() + "s");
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
