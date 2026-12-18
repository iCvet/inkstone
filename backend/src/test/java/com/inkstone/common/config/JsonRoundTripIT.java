package com.inkstone.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.money.DecimalScale;
import com.inkstone.common.redis.IdempotencyKey;
import com.inkstone.common.redis.IdempotentExecutor;
import com.inkstone.support.IntegrationTestBase;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.json.JsonMapper;

/**
 * 本应用写出的 JSON 能用同一 {@code JsonMapper} 读回（coding-standards 6-8：请求体收紧不改变全局 {@code BigDecimal} 反序列化）：用应用上下文中
 * 真实的 {@code JsonMapper} Bean（{@link InkstoneJacksonModule} 把金额写成字符串，{@link JacksonConfig} 收紧标量转换）。
 */
class JsonRoundTripIT extends IntegrationTestBase {

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private IdempotentExecutor idempotentExecutor;

    enum Status {
        PENDING_PAYMENT
    }

    record Payload(
            String orderNo,
            Long orderId,
            Boolean isPaid,
            Status status,
            BigDecimal totalAmount,
            @DecimalScale(6) BigDecimal costAmount,
            List<BigDecimal> prices,
            OffsetDateTime paidAt,
            LocalDateTime createdAt,
            LocalDate settleDate) {}

    private static Payload payload() {
        return new Payload(
                "DD2026121810000001",
                101L,
                false,
                Status.PENDING_PAYMENT,
                new BigDecimal("6800.00"),
                new BigDecimal("0.001280"),
                List.of(new BigDecimal("12.50"), new BigDecimal("0.00")),
                OffsetDateTime.of(2026, 12, 18, 10, 0, 0, 0, ZoneOffset.ofHours(8)),
                LocalDateTime.of(2026, 12, 18, 9, 30, 0),
                LocalDate.of(2026, 12, 31));
    }

    @Test
    @DisplayName("含金额（写成字符串）、时刻、日期、枚举的 record 写出后原样读回")
    void readsBackOwnJson() {
        Payload original = payload();
        String json = jsonMapper.writeValueAsString(original);
        assertThat(json).contains("\"total_amount\":\"6800.00\"", "\"cost_amount\":\"0.001280\"");

        assertThat(jsonMapper.readValue(json, Payload.class)).isEqualTo(original);
    }

    @Test
    @DisplayName("api.md 1.8 幂等重放：首次结果含金额，同键第二次读回首次结果且不再执行")
    void idempotentReplayWithAmount() {
        IdempotencyKey key = new IdempotencyKey(UUID.randomUUID().toString());
        AtomicInteger executions = new AtomicInteger();
        Payload first = idempotentExecutor.execute("buyer", 930_001, key, Payload.class, () -> {
            executions.incrementAndGet();
            return payload();
        });

        Payload replayed = idempotentExecutor.execute("buyer", 930_001, key, Payload.class, () -> {
            executions.incrementAndGet();
            return payload();
        });

        assertThat(replayed).isEqualTo(first);
        assertThat(executions).hasValue(1);
    }
}
