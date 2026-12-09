package com.inkstone.common.event;

/** 事件队列（architecture.md 3.9.3）：仲裁队列，超过投递次数进死信。 */
public enum EventQueue {
    NOTICE(EventTopology.NOTICE_QUEUE, 10),
    REFUND(EventTopology.REFUND_QUEUE, 10),
    KB_EMBEDDING(EventTopology.KB_EMBEDDING_QUEUE, 5);

    private final String queueName;
    private final int deliveryLimit;

    EventQueue(String queueName, int deliveryLimit) {
        this.queueName = queueName;
        this.deliveryLimit = deliveryLimit;
    }

    public String queueName() {
        return queueName;
    }

    /** 仲裁队列 {@code delivery-limit}：超过后进死信队列。 */
    public int deliveryLimit() {
        return deliveryLimit;
    }
}
