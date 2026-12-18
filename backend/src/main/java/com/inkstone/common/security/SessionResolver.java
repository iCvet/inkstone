package com.inkstone.common.security;

import com.inkstone.common.audit.OperatorType;

/** 会话查询端口（architecture.md 3.2，TL-A13）：鉴权拦截器经它查会话，由 account 模块实现，common 不依赖 account。 */
public interface SessionResolver {

    /**
     * @param accountType 本端要求的账号类型；会话属于其他账号类型时按不存在处理（三端账号互不通用，REQ-002 规则 2）
     * @param tokenDigest 会话令牌的 SHA-256 摘要（{@link SecureTokens#digest}）
     * @param refreshActivity 是否刷新会话的最后活跃时刻：后台端带 {@code X-Background-Request: 1} 的请求（定时刷新、角标轮询）不刷新，空闲计时
     *     照常推进（api.md 1.3「后台空闲计时」、REQ-002-AC3）；买家端一律刷新
     */
    SessionLookup resolve(OperatorType accountType, String tokenDigest, boolean refreshActivity);
}
