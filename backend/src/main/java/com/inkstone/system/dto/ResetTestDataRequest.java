package com.inkstone.system.dto;

/**
 * API-397 请求体（可省略）。
 *
 * @param dataset {@code BASE} / {@code DEMO}（缺省 {@code DEMO}），由 service 按白名单转换
 */
public record ResetTestDataRequest(String dataset) {}
