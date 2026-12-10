package com.inkstone.system.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * API-397 响应。
 *
 * @param dataset 本次重置的数据集
 * @param fixtures 已执行的 test 夹具（按请求顺序）
 * @param clockNow 重置完成时的时钟读数
 * @param resetAt 重置完成的真实时间
 * @param durationMs 重置耗时（毫秒）
 */
public record ResetTestDataResponse(
        String dataset, List<String> fixtures, OffsetDateTime clockNow, OffsetDateTime resetAt, long durationMs) {}
