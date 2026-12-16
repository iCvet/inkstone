package com.inkstone.common.security;

/** 按令牌查会话的结果：区分「没有会话」（40101）与「会话已过期」（40102）。 */
public sealed interface SessionLookup {

    /** 会话有效。 */
    record Active(CurrentUser user) implements SessionLookup {}

    /** 会话存在但已过期。 */
    record Expired() implements SessionLookup {}

    /** 没有对应的会话（从未登录、已退出，或令牌属于其他端的账号类型）。 */
    record NotFound() implements SessionLookup {}
}
