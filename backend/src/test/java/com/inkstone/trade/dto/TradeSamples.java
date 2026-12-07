package com.inkstone.trade.dto;

import com.inkstone.product.domain.ProductType;
import com.inkstone.shop.dto.ShopBrief;
import com.inkstone.trade.domain.OrderStatus;
import com.inkstone.trade.domain.SevenDayReturn;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** 订单类序列化测试的样例数据（ux-spec 6.13：墨石斋、G1 孤品）。 */
public final class TradeSamples {

    public static final OffsetDateTime CREATED_AT = OffsetDateTime.parse("2026-11-21T14:35:12+08:00");

    /** OrderSummary / OrderDetail 展开的摘要字段（api/trade.md 4.2，除 items）。 */
    public static final String[] HEADER_FIELDS = {
        "order_no",
        "status",
        "created_at",
        "shop",
        "item_count",
        "payable_amount",
        "refunded_amount",
        "pay_deadline",
        "paid_at",
        "shipped_at",
        "completed_at",
        "cancelled_at",
        "closed_at",
        "complete_method",
        "cancel_reason",
        "auto_confirm_at",
        "is_auto_confirm_paused",
        "aftersale_deadline",
        "has_active_aftersale",
        "active_aftersale_no"
    };

    private TradeSamples() {}

    public static OrderHeader header() {
        return new OrderHeader(
                "2026112114351201",
                OrderStatus.SHIPPED,
                CREATED_AT,
                ShopBrief.of(1L, "墨石斋"),
                1,
                new BigDecimal("6800"),
                BigDecimal.ZERO,
                CREATED_AT.plusMinutes(30),
                CREATED_AT.plusSeconds(28),
                CREATED_AT.plusMinutes(3),
                null,
                null,
                null,
                null,
                null,
                CREATED_AT.plusDays(10),
                false,
                null,
                false,
                null);
    }

    public static OrderItemSnapshot uniqueItem() {
        return new OrderItemSnapshot(
                9001L,
                1001L,
                5001L,
                ProductType.UNIQUE,
                "端溪麻子坑 蝠寿双全随形砚",
                "/files/pub/g1.jpg",
                null,
                new BigDecimal("6800"),
                1,
                new BigDecimal("6800"),
                SevenDayReturn.NOT_SUPPORTED,
                OrderItemSnapshot.UniqueConfirmation.at(CREATED_AT),
                BigDecimal.ZERO,
                0);
    }

    public static OrderSummary summary() {
        return new OrderSummary(header(), java.util.List.of(uniqueItem().brief()));
    }
}
