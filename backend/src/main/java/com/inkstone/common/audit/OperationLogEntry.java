package com.inkstone.common.audit;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 一条待写入的操作日志（database.md 4.48 / 5.17）。{@code targetType} 由动作决定（{@link OperationAction#targetType()}）。
 *
 * <pre>{@code
 * operationLogWriter.write(OperationLogEntry.of(Operator.ops(opsId, account), OperationAction.PARAM_UPDATE, paramId)
 *         .withValues(Map.of("code", "P-01", "param_value", "30"), Map.of("code", "P-01", "param_value", "15")));
 * }</pre>
 *
 * @param operator 操作人
 * @param action 动作编码
 * @param targetId 对象 ID（对象表的 {@code id}；参数为 {@code sys_param.id}）
 * @param reason 原因（驳回、下线、违规下架、冻结等），≤ 500 字；没有时为 null
 * @param beforeValue 修改前的值（JSON 对象，键 snake_case）；没有时为 null
 * @param afterValue 修改后的值；没有时为 null
 */
public record OperationLogEntry(
        Operator operator,
        OperationAction action,
        long targetId,
        String reason,
        Map<String, Object> beforeValue,
        Map<String, Object> afterValue) {

    /** {@code reason} 列长度（VARCHAR(500)）。 */
    public static final int REASON_MAX_LENGTH = 500;

    public OperationLogEntry {
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(action, "action");
        if (reason != null && reason.codePointCount(0, reason.length()) > REASON_MAX_LENGTH) {
            throw new IllegalArgumentException("reason exceeds " + REASON_MAX_LENGTH + " characters");
        }
        beforeValue = copy(beforeValue);
        afterValue = copy(afterValue);
    }

    public static OperationLogEntry of(Operator operator, OperationAction action, long targetId) {
        return new OperationLogEntry(operator, action, targetId, null, null, null);
    }

    public OperationLogEntry withReason(String reason) {
        return new OperationLogEntry(operator, action, targetId, reason, beforeValue, afterValue);
    }

    public OperationLogEntry withValues(Map<String, ?> before, Map<String, ?> after) {
        return new OperationLogEntry(operator, action, targetId, reason, copy(before), copy(after));
    }

    /** 对象类型（由动作决定）。 */
    public OperationTargetType targetType() {
        return action.targetType();
    }

    /** 保留键顺序、允许 null 值的只读副本。 */
    private static Map<String, Object> copy(Map<String, ?> values) {
        return values == null ? null : Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
