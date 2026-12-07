package com.inkstone.culture.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.inkstone.culture.domain.ArchiveCheckpoint;
import com.inkstone.culture.domain.ArchiveVersionStatus;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 档案版本摘要（api/culture.md 4.2）：除 {@code reviewer_name}、{@code voided_at}（取自操作日志）与派生的 {@code status_label}、
 * {@code is_effective} 外，与 {@code cul_archive_version} 列同名。
 *
 * @param isEffective 是否为当前生效版本
 * @param failedCheckpoints 驳回时勾选的不符要点（database.md 5.4），没有为空数组
 */
public record ArchiveVersionBrief(
        Long archiveVersionId,
        int versionNo,
        ArchiveVersionStatus status,
        Boolean isEffective,
        OffsetDateTime submittedAt,
        OffsetDateTime reviewedAt,
        String reviewerName,
        String rejectReason,
        List<ArchiveCheckpoint> failedCheckpoints,
        String offlineReason,
        OffsetDateTime offlineAt,
        OffsetDateTime voidedAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {

    @JsonProperty("status_label")
    public String statusLabel() {
        return status.label();
    }
}
