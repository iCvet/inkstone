package com.inkstone.system.dto;

/**
 * API-398 响应：{@code { "code": "P-10", "item": "daily_limit", "param_value": "2" }}。
 *
 * @param code 参数编码
 * @param item 生效的子项（P-10 / P-11；P-11 省略时为 {@code lock_duration}）；其他参数为 null
 * @param paramValue 覆盖后的值
 */
public record OverrideParamResponse(String code, String item, String paramValue) {}
