package com.inkstone.settlement.dto;

import com.inkstone.settlement.domain.SettlementStatus;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

/**
 * 结算汇总（api/settlement.md 4.3）。
 *
 * @param ledger 台账汇总（按全部筛选条件）
 * @param byStatus 各状态的笔数与商家应得，4 个状态都返回
 * @param settledCommissionTotal 已结算部分的佣金合计（REQ-037 规则 7）
 */
public record SettlementSummary(
        Ledger ledger, Map<SettlementStatus, StatusTotal> byStatus, BigDecimal settledCommissionTotal) {

    public SettlementSummary {
        if (!byStatus.keySet().equals(EnumSet.allOf(SettlementStatus.class))) {
            throw new IllegalArgumentException("by_status 须包含全部结算状态：" + byStatus.keySet());
        }
        byStatus = Collections.unmodifiableMap(new EnumMap<>(byStatus));
    }

    /** 台账汇总。 */
    public record Ledger(
            long count,
            BigDecimal paidTotal,
            BigDecimal refundedTotal,
            BigDecimal settleBaseTotal,
            BigDecimal commissionTotal,
            BigDecimal merchantTotal) {}

    /** 某一状态的笔数与商家应得合计。 */
    public record StatusTotal(long count, BigDecimal merchantTotal) {}
}
