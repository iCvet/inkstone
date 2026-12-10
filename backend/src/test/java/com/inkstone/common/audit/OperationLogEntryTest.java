package com.inkstone.common.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OperationLogEntryTest {

    @Test
    @DisplayName("database.md 5.17 对象类型由动作决定；原因与前后值可选，前后值保留键顺序并允许 null 值")
    void buildsEntry() {
        Map<String, Object> before = new HashMap<>();
        before.put("code", "P-01");
        before.put("param_value", null);

        OperationLogEntry entry = OperationLogEntry.of(Operator.ops(1, "admin"), OperationAction.PARAM_UPDATE, 3)
                .withReason("演示缩短")
                .withValues(before, Map.of("code", "P-01", "param_value", "15"));

        assertThat(entry.targetType()).isEqualTo(OperationTargetType.PARAM);
        assertThat(entry.reason()).isEqualTo("演示缩短");
        assertThat(entry.beforeValue()).containsEntry("param_value", null);
        assertThat(entry.afterValue()).containsEntry("param_value", "15");
        assertThatThrownBy(() -> entry.afterValue().put("x", 1)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(OperationLogEntry.of(Operator.system(), OperationAction.ORDER_TIMEOUT_CANCEL, 7)
                        .beforeValue())
                .isNull();
    }

    @Test
    @DisplayName("database.md 4.48 原因最多 500 字（按码点）")
    void reasonLengthLimited() {
        String max = "砚".repeat(OperationLogEntry.REASON_MAX_LENGTH);
        OperationLogEntry entry = OperationLogEntry.of(Operator.ops(1, "admin"), OperationAction.SHOP_FREEZE, 1);

        assertThat(entry.withReason(max).reason()).hasSize(500);
        assertThatThrownBy(() -> entry.withReason(max + "砚")).isInstanceOf(IllegalArgumentException.class);
        assertThat(entry.withReason("😀".repeat(500)).reason()).isNotNull();
    }
}
