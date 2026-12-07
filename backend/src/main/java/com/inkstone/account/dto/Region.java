package com.inkstone.account.dto;

/**
 * 行政区划节点（api/account.md 4.2）。
 *
 * @param code 6 位行政区划编码
 * @param regionLevel 1 省级、2 地级、3 县级（{@code sys_region.region_level}）
 * @param hasChildren 是否还有下级（区县为 false）
 */
public record Region(String code, String name, int regionLevel, Boolean hasChildren) {}
