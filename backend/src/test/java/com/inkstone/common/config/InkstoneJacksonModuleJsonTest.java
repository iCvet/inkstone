package com.inkstone.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.money.DecimalScale;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 全局出参格式（api.md 1.6、1.7；coding-standards 6-8）：时刻 +08:00 到秒；BigDecimal 默认 2 位小数，{@code @DecimalScale} 例外。 */
@JsonTest
class InkstoneJacksonModuleJsonTest {

    @Autowired
    private JsonMapper mapper;

    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private final Logger serializerLogger =
            (Logger) LoggerFactory.getLogger(InkstoneJacksonModule.DecimalStringSerializer.class);

    record Amounts(
            BigDecimal payableAmount, @DecimalScale(6) BigDecimal costAmount, List<BigDecimal> prices) {}

    record Moment(OffsetDateTime occurredAt) {}

    @BeforeEach
    void attachAppender() {
        logs.start();
        serializerLogger.addAppender(logs);
    }

    @AfterEach
    void detachAppender() {
        serializerLogger.detachAppender(logs);
    }

    @Test
    @DisplayName("金额默认 2 位小数字符串；@DecimalScale(6) 的 cost_amount 输出 6 位；末尾 0 的值不记日志")
    void scales() {
        JsonNode node = mapper.valueToTree(
                new Amounts(new BigDecimal("6800.0000"), new BigDecimal("0.00128"), List.of(new BigDecimal("12.5"))));

        assertThat(node.get("payable_amount").asString()).isEqualTo("6800.00");
        assertThat(node.get("cost_amount").asString()).isEqualTo("0.001280");
        assertThat(node.get("prices").get(0).asString()).isEqualTo("12.50");
        assertThat(logs.list).isEmpty();
    }

    @Test
    @DisplayName("舍入会改变数值时按 HALF_UP 照常输出，并记 ERROR（含类名与字段名）")
    void roundingThatChangesValueIsLogged() {
        JsonNode node =
                mapper.valueToTree(new Amounts(new BigDecimal("16.665"), new BigDecimal("0.0000005"), List.of()));

        assertThat(node.get("payable_amount").asString()).isEqualTo("16.67");
        assertThat(node.get("cost_amount").asString()).isEqualTo("0.000001");
        assertThat(logs.list).hasSize(2).allSatisfy(event -> {
            assertThat(event.getLevel()).isEqualTo(Level.ERROR);
            assertThat(event.getFormattedMessage()).contains(Amounts.class.getName());
        });
        assertThat(logs.list.get(0).getFormattedMessage())
                .contains("payable_amount")
                .contains("16.665");
    }

    @Test
    @DisplayName("时刻统一输出北京时间、精确到秒、带 +08:00")
    void offsetDateTime() {
        JsonNode node =
                mapper.valueToTree(new Moment(OffsetDateTime.of(2026, 11, 21, 6, 35, 12, 987_000_000, ZoneOffset.UTC)));

        assertThat(node.get("occurred_at").asString()).isEqualTo("2026-11-21T14:35:12+08:00");
    }
}
