package com.inkstone.account.dto.buyer;

/** API-006 响应：固定为 {@code true}（未登录调用也返回成功）。 */
public record LogoutResponse(boolean loggedOut) {}
