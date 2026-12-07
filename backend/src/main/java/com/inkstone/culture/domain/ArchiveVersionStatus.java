package com.inkstone.culture.domain;

import com.inkstone.common.dict.DictEnum;

/** 文化档案版本状态（database.md 5.4 `cul_archive_version.status`）。 */
public enum ArchiveVersionStatus implements DictEnum {
    DRAFT("草稿"),
    PENDING_REVIEW("待审核"),
    APPROVED("已通过"),
    REJECTED("已驳回"),
    EXPIRED("已失效"),
    OFFLINE("已下线"),
    VOIDED("已作废");

    private final String label;

    ArchiveVersionStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
