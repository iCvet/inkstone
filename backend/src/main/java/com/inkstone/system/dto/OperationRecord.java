package com.inkstone.system.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.inkstone.common.audit.OperationAction;
import com.inkstone.common.audit.OperatorType;
import java.time.OffsetDateTime;

/**
 * 操作记录（api/system.md 4.3）：订单、售后、结算、退回单、档案、条目等详情的「操作记录 / 处理记录」，数组按时间倒序。
 *
 * @param operatorName 买家昵称 / 店铺名（审核通过前为申请的店铺名）/ 运营账号；{@code SYSTEM} 为 null；买家视图中运营为 null
 * @param note 原因、修改前 → 修改后、批次号等（已按视图脱敏）
 */
public record OperationRecord(
        OffsetDateTime occurredAt,
        OperatorType operatorType,
        String operatorName,
        OperationAction action,
        String note) {

    /** 动作中文名（database.md 5.17「含义」列）。 */
    @JsonProperty("action_label")
    public String actionLabel() {
        return action.label();
    }
}
