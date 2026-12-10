package com.inkstone.support;

import java.util.concurrent.CountDownLatch;

/** 单元测试中模拟「不理会中断的阻塞调用」（如停止等待期间不结束的批次）。 */
public final class Latches {

    private Latches() {}

    /** 等待闩锁且不响应中断；等待期间被中断时，返回前恢复中断标志。 */
    public static void awaitIgnoringInterrupts(CountDownLatch latch) {
        boolean interrupted = false;
        while (true) {
            try {
                latch.await();
                break;
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
