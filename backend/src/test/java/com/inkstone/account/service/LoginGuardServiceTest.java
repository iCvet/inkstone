package com.inkstone.account.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.common.audit.OperatorType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** 锁定与并发计数的行为由 {@code BuyerAuthIT} 覆盖。 */
class LoginGuardServiceTest {

    @Test
    @DisplayName("SYSTEM 不是可登录的账号类型：校验凭证之前即拒绝")
    void rejectsSystemAccountType() {
        LoginGuardService service = new LoginGuardService(null, null, null, null);
        assertThatThrownBy(() -> service.attempt(OperatorType.SYSTEM, "system", () -> {
                    throw new AssertionError("credential must not be checked");
                }))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("P-11 在已有事务中调用即报错，不校验凭证：否则抛出拒绝时失败计数随外层事务回滚，锁定失效")
    void rejectsCallInsideTransaction() {
        LoginGuardService service = new LoginGuardService(null, null, null, null);
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            assertThatThrownBy(() -> service.attempt(OperatorType.BUYER, "13800000001", () -> {
                        throw new AssertionError("credential must not be checked");
                    }))
                    .isInstanceOf(IllegalStateException.class);
        } finally {
            TransactionSynchronizationManager.clear();
        }
    }
}
