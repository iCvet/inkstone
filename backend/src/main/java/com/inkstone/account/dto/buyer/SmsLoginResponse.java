package com.inkstone.account.dto.buyer;

import java.time.OffsetDateTime;

/**
 * API-002 响应；会话令牌只在 {@code Set-Cookie} 中，不出现在响应体。
 *
 * @param isNewBuyer 本次是否自动注册
 * @param sessionExpiresAt 会话绝对过期时刻
 */
public record SmsLoginResponse(BuyerProfile buyer, boolean isNewBuyer, OffsetDateTime sessionExpiresAt) {}
