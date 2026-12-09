package com.inkstone.common.event;

import java.time.OffsetDateTime;
import tools.jackson.databind.JsonNode;

/**
 * 消息信封（architecture.md 3.9.2）：消息体 JSON，snake_case。消费者以 {@code event_id} 记日志并据此或业务唯一键实现幂等；
 * {@code payload} 按事件类型转换为对应的载荷 record。
 *
 * @param eventId 事件 ID（UUID），同时是消息的 {@code message_id}
 * @param eventType 事件类型编码（database.md 5.19），同时是路由键与消息的 {@code type}
 * @param occurredAt 事件发生时刻（北京时间）
 * @param aggregateType 聚合类型
 * @param aggregateId 聚合 ID
 * @param payload 载荷
 */
public record EventEnvelope(
        String eventId,
        String eventType,
        OffsetDateTime occurredAt,
        String aggregateType,
        long aggregateId,
        JsonNode payload) {}
