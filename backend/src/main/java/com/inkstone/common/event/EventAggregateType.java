package com.inkstone.common.event;

/** 事件聚合类型（database.md 5.19 {@code sys_outbox_event.aggregate_type}：同 5.14 {@code target_type}，另加 PAYMENT、RETURN_BACK、KB_CHUNK）。 */
public enum EventAggregateType {
    ORDER,
    AFTERSALE,
    CS_CONVERSATION,
    PRODUCT,
    ARCHIVE,
    APPLICATION,
    SETTLEMENT,
    SHOP,
    PAYMENT,
    RETURN_BACK,
    KB_CHUNK
}
