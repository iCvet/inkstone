package com.inkstone.common.security;

import com.inkstone.common.audit.OperatorType;

/**
 * 当前登录身份，只取自会话（NFR-007：不采信请求中的用户标识）。controller 以方法参数接收：需要登录的接口声明 {@code CurrentUser}，
 * {@link GuestAllowed} 接口声明 {@code Optional<CurrentUser>}（见 {@link CurrentUserArgumentResolver}）。
 *
 * @param accountType 账号类型（不含 {@code SYSTEM}）
 * @param accountId 账号 ID
 * @param tokenDigest 会话令牌摘要，供退出、查询当前会话使用；不是令牌原值
 */
public record CurrentUser(OperatorType accountType, long accountId, String tokenDigest) {}
