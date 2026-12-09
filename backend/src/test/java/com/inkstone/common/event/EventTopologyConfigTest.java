package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Exchange;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.core.Queue;

/** RabbitMQ 拓扑（architecture.md 3.9.3）。 */
class EventTopologyConfigTest {

    private final Declarables declarables = new EventTopologyConfig().eventTopology();

    @Test
    @DisplayName("architecture.md 3.9.3 交换机：inkstone.events 为持久 topic，inkstone.dlx 为持久 direct")
    void exchanges() {
        assertThat(declarables.getDeclarablesByType(Exchange.class))
                .extracting(Exchange::getName, Exchange::getType, Exchange::isDurable)
                .containsExactlyInAnyOrder(
                        tuple("inkstone.events", ExchangeTypes.TOPIC, true),
                        tuple("inkstone.dlx", ExchangeTypes.DIRECT, true));
    }

    @Test
    @DisplayName("architecture.md 3.9.3 队列：仲裁队列与 delivery-limit（notice 10、refund 10、kb-embedding 5），死信到 <队列>.dlq")
    void quorumQueuesWithDeadLetter() {
        Map<String, Queue> queues = declarables.getDeclarablesByType(Queue.class).stream()
                .collect(Collectors.toMap(Queue::getName, q -> q));
        assertThat(queues)
                .containsOnlyKeys(
                        "inkstone.notice",
                        "inkstone.notice.dlq",
                        "inkstone.refund",
                        "inkstone.refund.dlq",
                        "inkstone.kb-embedding",
                        "inkstone.kb-embedding.dlq");
        assertThat(queues.values()).allSatisfy(queue -> {
            assertThat(queue.isDurable()).isTrue();
            assertThat(queue.isAutoDelete()).isFalse();
            assertThat(queue.getArguments()).containsEntry("x-queue-type", "quorum");
        });
        assertQueue(queues.get("inkstone.notice"), 10);
        assertQueue(queues.get("inkstone.refund"), 10);
        assertQueue(queues.get("inkstone.kb-embedding"), 5);
    }

    @Test
    @DisplayName("architecture.md 3.9.3 绑定：路由键 = 事件类型，按消费方队列绑定；死信队列按原队列名绑定到 inkstone.dlx")
    void bindings() {
        List<Binding> bindings = declarables.getDeclarablesByType(Binding.class);
        for (EventType type : EventType.values()) {
            assertThat(bindings)
                    .filteredOn(b -> b.getExchange().equals("inkstone.events")
                            && b.getRoutingKey().equals(type.code()))
                    .singleElement()
                    .extracting(Binding::getDestination)
                    .isEqualTo(type.queue().queueName());
        }
        assertThat(bindings)
                .filteredOn(b -> b.getExchange().equals("inkstone.events"))
                .hasSize(EventType.values().length);
        assertThat(bindings)
                .filteredOn(b -> b.getDestination().equals("inkstone.refund"))
                .extracting(Binding::getRoutingKey)
                .containsExactly("refund.requested");
        assertThat(bindings)
                .filteredOn(b -> b.getDestination().equals("inkstone.kb-embedding"))
                .extracting(Binding::getRoutingKey)
                .containsExactly("kb.chunks.created");
        for (EventQueue queue : EventQueue.values()) {
            assertThat(bindings)
                    .filteredOn(b -> b.getExchange().equals("inkstone.dlx"))
                    .filteredOn(b -> b.getDestination().equals(queue.queueName() + ".dlq"))
                    .singleElement()
                    .extracting(Binding::getRoutingKey)
                    .isEqualTo(queue.queueName());
        }
    }

    private static void assertQueue(Queue queue, int deliveryLimit) {
        assertThat(queue.getArguments())
                .containsEntry("x-delivery-limit", deliveryLimit)
                .containsEntry("x-dead-letter-exchange", "inkstone.dlx")
                .containsEntry("x-dead-letter-routing-key", queue.getName());
    }
}
