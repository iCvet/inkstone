package com.inkstone.common.event;

/**
 * 事件类型（database.md 5.19）：编码即 {@code sys_outbox_event.event_type} 与 RabbitMQ 路由键；{@link #queue()} 为消费方队列
 * （消费方 message → {@code inkstone.notice}，payment → {@code inkstone.refund}，knowledge → {@code inkstone.kb-embedding}）。
 * 新增事件类型先在 5.19 登记（coding-standards 7.3-2）。
 */
public enum EventType {
    ORDER_PAID("order.paid", EventQueue.NOTICE),
    ORDER_TIMEOUT_CANCELLED("order.timeout_cancelled", EventQueue.NOTICE),
    ORDER_SHIPPED("order.shipped", EventQueue.NOTICE),
    ORDER_CONFIRMED("order.confirmed", EventQueue.NOTICE),
    ORDER_AUTO_CONFIRMED("order.auto_confirmed", EventQueue.NOTICE),
    ORDER_PAY_REMINDER("order.pay_reminder", EventQueue.NOTICE),
    AFTERSALE_CREATED("aftersale.created", EventQueue.NOTICE),
    AFTERSALE_STATUS_CHANGED("aftersale.status_changed", EventQueue.NOTICE),
    AFTERSALE_DEADLINE_REMINDER("aftersale.deadline_reminder", EventQueue.NOTICE),
    AFTERSALE_RETURN_SHIPPED("aftersale.return_shipped", EventQueue.NOTICE),
    REFUND_REQUESTED("refund.requested", EventQueue.REFUND),
    RETURN_BACK_RETURNED("return_back.returned", EventQueue.NOTICE),
    CS_LEAVE_MESSAGE_CREATED("cs.leave_message.created", EventQueue.NOTICE),
    CS_MERCHANT_REPLIED("cs.merchant_replied", EventQueue.NOTICE),
    ARCHIVE_REVIEWED("archive.reviewed", EventQueue.NOTICE),
    APPLICATION_REVIEWED("application.reviewed", EventQueue.NOTICE),
    PRODUCT_VIOLATION_OFF("product.violation_off", EventQueue.NOTICE),
    SHOP_FROZEN("shop.frozen", EventQueue.NOTICE),
    PRODUCT_VIOLATION_LIFTED("product.violation_lifted", EventQueue.NOTICE),
    SHOP_UNFROZEN("shop.unfrozen", EventQueue.NOTICE),
    SETTLEMENT_SETTLED("settlement.settled", EventQueue.NOTICE),
    KB_CHUNKS_CREATED("kb.chunks.created", EventQueue.KB_EMBEDDING);

    private final String code;
    private final EventQueue queue;

    EventType(String code, EventQueue queue) {
        this.code = code;
        this.queue = queue;
    }

    /** 编码 = 路由键，如 {@code order.paid}。 */
    public String code() {
        return code;
    }

    /** 消费方队列。 */
    public EventQueue queue() {
        return queue;
    }
}
