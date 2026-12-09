package com.inkstone.common.event;

/**
 * RabbitMQ 拓扑名称（architecture.md 3.9.3）。常量供消费者 {@code @RabbitListener(queues = ...)} 引用；声明见
 * {@link EventTopologyConfig}。
 */
public final class EventTopology {

    /** 事件交换机（topic，持久）：路由键 = 事件类型。 */
    public static final String EXCHANGE = "inkstone.events";

    /** 死信交换机（direct）：路由键 = 原队列名，投到 {@code <队列>.dlq}。 */
    public static final String DEAD_LETTER_EXCHANGE = "inkstone.dlx";

    /** 站内消息与桌面通知（消费方 message）。 */
    public static final String NOTICE_QUEUE = "inkstone.notice";

    /** 退款执行（消费方 payment）。 */
    public static final String REFUND_QUEUE = "inkstone.refund";

    /** 知识片段向量生成（消费方 knowledge）。 */
    public static final String KB_EMBEDDING_QUEUE = "inkstone.kb-embedding";

    private EventTopology() {}

    /** 队列对应的死信队列名。 */
    public static String deadLetterQueue(String queue) {
        return queue + ".dlq";
    }
}
