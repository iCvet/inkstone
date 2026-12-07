package com.inkstone.aftersale.dto;

import com.inkstone.aftersale.domain.AftersaleEntryState;

/**
 * 售后入口（api/aftersale.md 4.3，订单详情 {@code items[].aftersale_entry}、订单列表单商品订单）。结构先行定义，S2 填充。
 *
 * @param activeAftersaleNo {@code IN_PROGRESS} 时的售后单号
 * @param applyCount 已申请次数
 * @param applyLimit 次数上限（P-17）
 */
public record AftersaleEntry(AftersaleEntryState state, String activeAftersaleNo, int applyCount, int applyLimit) {}
