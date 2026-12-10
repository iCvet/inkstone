package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.audit.OperationAction;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.system.domain.OperationLog;
import com.inkstone.system.domain.OperationRecordAudience;
import com.inkstone.system.dto.OperationLogItem;
import com.inkstone.system.dto.OperationRecord;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OperationRecordServiceTest {

    @Test
    @DisplayName("api/system.md 4.3 组装：时刻 +08:00、动作与中文名、名称本身、说明缺省取原因")
    void assemblesRecord() {
        OperationRecord record = OperationRecordService.toRecord(
                log("OPS", 1L, "运营管理员（admin）", "ARCHIVE_REJECT", "坑口与图片不符"),
                OperationRecordAudience.OPS,
                OperationLogItem::reason);

        assertThat(record.occurredAt()).isEqualTo(OffsetDateTime.parse("2026-11-20T17:05:00+08:00"));
        assertThat(record.operatorType()).isEqualTo(OperatorType.OPS);
        assertThat(record.operatorName()).isEqualTo("admin");
        assertThat(record.action()).isEqualTo(OperationAction.ARCHIVE_REJECT);
        assertThat(record.actionLabel()).isEqualTo("驳回");
        assertThat(record.note()).isEqualTo("坑口与图片不符");
    }

    @Test
    @DisplayName("ux-spec 6.17 买家视图不出现运营账号（operator_name 为 null）；商家与运营视图保留")
    void hidesOpsNameFromBuyer() {
        OperationLog log = log("OPS", 1L, "运营管理员（admin）", "REFUND_RETRY", null);

        assertThat(OperationRecordService.toRecord(log, OperationRecordAudience.BUYER, OperationLogItem::reason)
                        .operatorName())
                .isNull();
        assertThat(OperationRecordService.toRecord(log, OperationRecordAudience.MERCHANT, OperationLogItem::reason)
                        .operatorName())
                .isEqualTo("admin");
    }

    @Test
    @DisplayName("系统操作的 operator_name 为 null；说明函数可读取前后值")
    void systemOperatorAndCustomNote() {
        OperationLog log = log("SYSTEM", null, "系统", "PARAM_UPDATE", null);
        log.setBeforeValue(Map.of("code", "P-01", "param_value", "30"));
        log.setAfterValue(Map.of("code", "P-01", "param_value", "15"));

        OperationRecord record = OperationRecordService.toRecord(
                log,
                OperationRecordAudience.OPS,
                item -> item.beforeValue().get("param_value") + " → "
                        + item.afterValue().get("param_value"));

        assertThat(record.operatorName()).isNull();
        assertThat(record.note()).isEqualTo("30 → 15");
    }

    private static OperationLog log(String type, Long id, String name, String action, String reason) {
        OperationLog log = new OperationLog();
        log.setOperatorType(type);
        log.setOperatorId(id);
        log.setOperatorName(name);
        log.setAction(action);
        log.setReason(reason);
        log.setCreatedAt(LocalDateTime.parse("2026-11-20T17:05:00"));
        return log;
    }
}
