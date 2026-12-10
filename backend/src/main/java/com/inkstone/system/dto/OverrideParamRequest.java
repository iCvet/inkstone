package com.inkstone.system.dto;

/**
 * API-398 请求体。
 *
 * @param paramValue 正整数字符串（时长类为分钟），由 service 校验
 */
public record OverrideParamRequest(String paramValue) {}
