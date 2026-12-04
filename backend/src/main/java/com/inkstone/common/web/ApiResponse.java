package com.inkstone.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 统一响应结构（api.md 1.4）：成功与失败相同。可空字段返回 null 不省略；{@code errors} 只在 40001 时出现。
 *
 * @param code 0 成功；非 0 为错误码
 * @param message 成功为 ok；失败为错误码映射的统一文案
 * @param data 业务数据；失败时可携带结构化参数
 * @param errors 字段级错误，仅 40001
 * @param requestId 请求 ID，与日志关联
 * @param serverTime 服务器当前时间（北京时间，整秒）
 */
public record ApiResponse<T>(
        int code,
        String message,
        T data,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<FieldErrorItem> errors,
        String requestId,
        OffsetDateTime serverTime) {

    public static final int SUCCESS_CODE = 0;
    public static final String SUCCESS_MESSAGE = "ok";

    /**
     * 字段级错误（api.md 1.4）。
     *
     * @param field 请求中的字段名（snake_case）或请求头名
     * @param code 字段错误码，如 REQUIRED、LENGTH
     * @param message 字段错误文案
     */
    public record FieldErrorItem(String field, String code, String message) {}
}
