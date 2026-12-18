package com.inkstone.account.service;

import java.time.Duration;

/** 商家 / 运营后台的会话时长（REQ-002 规则 5、api/account.md 第 1 节「有效期」）：会话 Cookie，不提供保持登录。 */
final class AdminSessions {

    /** 绝对有效期。 */
    static final Duration VALIDITY = Duration.ofHours(24);

    /** 无操作超时（{@code acc_session.idle_timeout_minutes} = 120）。 */
    static final Duration IDLE_TIMEOUT = Duration.ofHours(2);

    private AdminSessions() {}
}
