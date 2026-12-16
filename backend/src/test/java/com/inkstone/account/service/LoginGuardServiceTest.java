package com.inkstone.account.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.common.audit.OperatorType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
}
