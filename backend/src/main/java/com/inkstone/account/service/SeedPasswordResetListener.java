package com.inkstone.account.service;

import com.inkstone.system.port.TestDataResetListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 测试环境重置（API-397 第 5 步，仅 test profile）：种子已恢复为 {@code password_hash} 为空，重跑启动时的初始密码写入例程。 */
@Component
@Profile("test")
class SeedPasswordResetListener implements TestDataResetListener {

    private final SeedPasswordService seedPasswordService;

    SeedPasswordResetListener(SeedPasswordService seedPasswordService) {
        this.seedPasswordService = seedPasswordService;
    }

    @Override
    public void onDataReset() {
        seedPasswordService.writeMissing();
    }
}
