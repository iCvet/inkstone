package com.inkstone.account.dto.buyer;

import java.time.OffsetDateTime;

/** API-007 响应：未登录时 {@code buyer}、{@code session} 为 {@code null}。 */
public record CurrentBuyerResponse(boolean isLoggedIn, BuyerProfile buyer, SessionInfo session) {

    public static CurrentBuyerResponse guest() {
        return new CurrentBuyerResponse(false, null, null);
    }

    /**
     * 当前会话。
     *
     * @param expiresAt 绝对过期时刻
     * @param isRemember 是否勾选了网页 7 天免登录
     * @param isDesktop 是否为客户端保持登录会话
     */
    public record SessionInfo(OffsetDateTime expiresAt, boolean isRemember, boolean isDesktop) {}
}
