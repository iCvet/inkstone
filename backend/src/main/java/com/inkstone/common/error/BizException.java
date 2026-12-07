package com.inkstone.common.error;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 业务拒绝（coding-standards 4.1.1）：错误码决定 HTTP 状态与文案；结构化参数按键放进 {@code data}，
 * 键为 api.md 2.5 登记的 snake_case 字面量，文案占位符用同名键渲染。
 *
 * <pre>{@code
 * throw BizException.of(ErrorCode.TRADE_STOCK_INSUFFICIENT).with("available", available);
 * throw BizException.invalidField("reason", FieldErrorItem.REQUIRED, "请选择售后原因");
 * }</pre>
 */
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode errorCode;

    /** 允许 null 值，保持放入顺序。 */
    private final transient Map<String, Object> data = new LinkedHashMap<>();

    /** 只在 40001 时非空。 */
    private final transient List<FieldErrorItem> fieldErrors;

    public BizException(ErrorCode errorCode) {
        this(errorCode, List.of());
    }

    private BizException(ErrorCode errorCode, List<FieldErrorItem> fieldErrors) {
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode");
        this.fieldErrors = List.copyOf(fieldErrors);
    }

    public static BizException of(ErrorCode errorCode) {
        return new BizException(errorCode);
    }

    /** 40001，单个字段（如售后原因不在 6 项枚举内，api.md 2.4）。 */
    public static BizException invalidField(String field, String code, String message) {
        return invalidFields(List.of(new FieldErrorItem(field, code, message)));
    }

    /** 40001，多个字段。 */
    public static BizException invalidFields(List<FieldErrorItem> errors) {
        if (errors.isEmpty()) {
            throw new IllegalArgumentException("40001 至少需要一个字段错误");
        }
        return new BizException(ErrorCode.PARAM_INVALID, errors);
    }

    /**
     * 放入一个 data 键（键名与 api.md 2.5 逐字一致），返回自身便于链式调用。
     *
     * @throws IllegalStateException 40001 不带 data（api.md 1.4），字段问题只放 errors
     */
    public BizException with(String key, Object value) {
        if (errorCode == ErrorCode.PARAM_INVALID) {
            throw new IllegalStateException("40001 不带 data，请用 invalidField / invalidFields");
        }
        data.put(Objects.requireNonNull(key, "key"), value);
        return this;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    /** 只读视图；没有 data 时为空 Map。 */
    public Map<String, Object> getData() {
        return Collections.unmodifiableMap(data);
    }

    /** 只读；非 40001 时为空 List。 */
    public List<FieldErrorItem> getFieldErrors() {
        return fieldErrors;
    }

    /** 每次调用时用当前 data 渲染文案模板。 */
    @Override
    public String getMessage() {
        return MessageTemplate.render(errorCode.getMessageTemplate(), data);
    }
}
