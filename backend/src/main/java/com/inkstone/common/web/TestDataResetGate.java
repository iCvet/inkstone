package com.inkstone.common.web;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * 测试数据重置的闸门（API-397，database.md 8.1「重置期间拒绝其他请求」；只在 test profile 存在，单实例前提）：
 *
 * <ul>
 *   <li>重置进行中时 {@link TestDataResetGateFilter} 对其他 {@code /api/} 请求返回 50301；同一时刻只允许一次重置；
 *   <li>维护在途请求计数（测试辅助路径不计入）：重置第 1 步关闭闸门后用 {@link #awaitIdle} 等待此前已通过闸门的请求结束。
 * </ul>
 *
 * 计数按 servlet 请求处理线程计：已转入异步的流式响应（SSE）在处理线程返回时即不再计入（api/system.md API-397 第 1 步 (b)）。
 */
public class TestDataResetGate {

    private boolean resetting;
    private int inFlight;

    /** 开始重置；已有重置在进行时返回 false。 */
    public synchronized boolean tryEnter() {
        if (resetting) {
            return false;
        }
        resetting = true;
        return true;
    }

    /** 重置结束（成功或失败都要调用）。 */
    public synchronized void exit() {
        resetting = false;
    }

    public synchronized boolean isResetting() {
        return resetting;
    }

    /** 请求进入：未在重置时计入在途并返回 true；重置进行中返回 false（不计入）。 */
    public synchronized boolean tryAcquire() {
        if (resetting) {
            return false;
        }
        inFlight++;
        return true;
    }

    /** {@link #tryAcquire} 成功的请求处理结束。 */
    public synchronized void release() {
        inFlight--;
        if (inFlight == 0) {
            notifyAll();
        }
    }

    public synchronized int inFlight() {
        return inFlight;
    }

    /**
     * 等待在途请求归零，最长 {@code timeout}；返回是否已归零。
     *
     * @throws InterruptedException 等待被中断
     */
    public synchronized boolean awaitIdle(Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (inFlight > 0) {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) {
                return false;
            }
            TimeUnit.NANOSECONDS.timedWait(this, remaining);
        }
        return true;
    }
}
