package com.inkstone.system.dto;

/**
 * API-398 请求体。
 *
 * @param paramValue 正整数字符串，按参数（子项）的单位解释，由 service 校验
 * @param item 复合参数的子项：P-10 必填（{@code ttl} / {@code resend_interval} / {@code daily_limit}），P-11 可省略（缺省
 *     {@code lock_duration}，另有 {@code max_failures}）；其他参数不得传
 */
public record OverrideParamRequest(String paramValue, String item) {}
