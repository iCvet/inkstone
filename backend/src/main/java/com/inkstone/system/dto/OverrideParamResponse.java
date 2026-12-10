package com.inkstone.system.dto;

/**
 * API-398 响应：{@code { "code": "P-02", "param_value": "2" }}。
 *
 * @param code 参数编码
 * @param paramValue 覆盖后的值
 */
public record OverrideParamResponse(String code, String paramValue) {}
