package com.inkstone.system.domain;

/**
 * 操作记录的查看方（api/system.md 4.3、ux-spec 6.17）：买家视图中运营操作人的名称不返回（前端显示「平台」），不出现运营账号。
 */
public enum OperationRecordAudience {
    BUYER,
    MERCHANT,
    OPS
}
