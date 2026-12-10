package com.inkstone.common.web;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 测试数据重置进行中的标记（API-397，database.md 8.1「重置期间拒绝其他请求」；只在 test profile 存在，单实例前提）：重置期间
 * {@link TestDataResetGateFilter} 对其他 {@code /api/} 请求返回 50301；同一时刻只允许一次重置。
 */
public class TestDataResetGate {

    private final AtomicBoolean resetting = new AtomicBoolean();

    /** 开始重置；已有重置在进行时返回 false。 */
    public boolean tryEnter() {
        return resetting.compareAndSet(false, true);
    }

    /** 重置结束（成功或失败都要调用）。 */
    public void exit() {
        resetting.set(false);
    }

    public boolean isResetting() {
        return resetting.get();
    }
}
