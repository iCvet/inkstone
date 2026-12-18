package com.inkstone.account.dto;

/** 三端退出登录（API-006 / 020 / 023）的响应：固定为 {@code true}（未登录调用也返回成功）。 */
public record LogoutResponse(boolean loggedOut) {}
