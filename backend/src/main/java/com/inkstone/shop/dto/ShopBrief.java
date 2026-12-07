package com.inkstone.shop.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.inkstone.common.web.ViewShaped;
import java.util.Optional;

/**
 * 店铺对象（api.md 1.4）：{@code {shop_id, shop_name, logo_url?}}，各分册引用、不另定义。
 *
 * @param logoUrl {@code logo_url} 按需返回：Java {@code null} 表示不返回该字段；{@code Optional.empty()} 表示返回 {@code null}（店铺未设置 Logo）
 */
@ViewShaped
public record ShopBrief(
        Long shopId,
        String shopName,
        @JsonInclude(JsonInclude.Include.NON_NULL) Optional<String> logoUrl) {

    /** 不带 Logo 的形式（多数场景）。 */
    public static ShopBrief of(Long shopId, String shopName) {
        return new ShopBrief(shopId, shopName, null);
    }

    /** 带 Logo 的形式；未设置 Logo 时 {@code logo_url} 为 null。 */
    public static ShopBrief withLogo(Long shopId, String shopName, String logoUrl) {
        return new ShopBrief(shopId, shopName, Optional.ofNullable(logoUrl));
    }
}
