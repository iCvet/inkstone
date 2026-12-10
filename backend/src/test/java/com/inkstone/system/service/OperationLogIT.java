package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.common.audit.OperationAction;
import com.inkstone.common.audit.OperationLogEntry;
import com.inkstone.common.audit.OperationLogWriter;
import com.inkstone.common.audit.OperationTargetType;
import com.inkstone.common.audit.Operator;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.system.domain.OperationRecordAudience;
import com.inkstone.system.dto.OperationRecord;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

/** 操作日志在真实 MySQL 上的写入（与业务同事务）与操作记录查询（NFR-014）。 */
class OperationLogIT extends IntegrationTestBase {

    @Autowired
    private OperationLogWriter writer;

    @Autowired
    private OperationRecordService recordService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("NFR-014 关键操作记录操作人、时间、对象与前后值（JSON），按对象查询时间倒序")
    void writesAndListsRecords() {
        long paramId = uniqueTargetId();
        Map<String, Object> before = new LinkedHashMap<>();
        before.put("code", "P-01");
        before.put("param_value", "30");
        transactionTemplate.executeWithoutResult(status ->
                writer.write(OperationLogEntry.of(Operator.ops(1, "admin"), OperationAction.PARAM_UPDATE, paramId)
                        .withValues(before, Map.of("code", "P-01", "param_value", "15"))));
        transactionTemplate.executeWithoutResult(
                status -> writer.write(OperationLogEntry.of(Operator.system(), OperationAction.PARAM_UPDATE, paramId)
                        .withReason("系统回填")));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT operator_type, operator_id, operator_name, action, target_type, before_value, after_value"
                        + " FROM sys_operation_log WHERE target_type = 'PARAM' AND target_id = ? AND operator_type = 'OPS'",
                paramId);
        assertThat(row)
                .containsEntry("operator_type", "OPS")
                .containsEntry("operator_id", 1L)
                .containsEntry("operator_name", "运营管理员（admin）")
                .containsEntry("action", "PARAM_UPDATE")
                .containsEntry("target_type", "PARAM");
        assertThat(row.get("before_value").toString())
                .contains("\"param_value\"")
                .contains("\"30\"");

        List<OperationRecord> records = recordService.listRecords(
                OperationTargetType.PARAM,
                paramId,
                OperationRecordAudience.OPS,
                item -> item.reason() != null
                        ? item.reason()
                        : item.beforeValue().get("param_value") + " → "
                                + item.afterValue().get("param_value"));

        assertThat(records)
                .extracting(OperationRecord::operatorType, OperationRecord::operatorName, OperationRecord::note)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(OperatorType.SYSTEM, null, "系统回填"),
                        org.assertj.core.groups.Tuple.tuple(OperatorType.OPS, "admin", "30 → 15"));
        assertThat(records.get(0).occurredAt()).isAfterOrEqualTo(records.get(1).occurredAt());
    }

    @Test
    @DisplayName("NFR-014 与业务同一事务：业务回滚则日志不留")
    void rolledBackWithBusiness() {
        long targetId = uniqueTargetId();

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
                    writer.write(OperationLogEntry.of(Operator.ops(1, "admin"), OperationAction.SHOP_FREEZE, targetId)
                            .withReason("违规"));
                    throw new IllegalStateException("业务失败");
                }))
                .isInstanceOf(IllegalStateException.class);

        assertThat(recordService.listRecords(OperationTargetType.SHOP, targetId, OperationRecordAudience.OPS))
                .isEmpty();
    }

    @Test
    @DisplayName("NFR-014 不在事务中写日志直接报错，不会单独提交")
    void requiresTransaction() {
        long targetId = uniqueTargetId();

        assertThatThrownBy(() -> writer.write(
                        OperationLogEntry.of(Operator.system(), OperationAction.ORDER_TIMEOUT_CANCEL, targetId)))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThat(recordService.listRecords(OperationTargetType.ORDER, targetId, OperationRecordAudience.OPS))
                .isEmpty();
    }

    /** 共用数据库：每个用例取不同的对象 ID，互不干扰。 */
    private static long uniqueTargetId() {
        return ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
    }
}
