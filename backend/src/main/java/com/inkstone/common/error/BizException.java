package com.inkstone.common.error;

import java.util.Map;

/**
 * 业务拒绝（coding-standards 4.1）：用户看到的文案由错误码映射，参数按文案占位符顺序填充，
 * 并以「变量名 → 值」放进响应 data 供前端渲染。
 */
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode errorCode;
    private final transient Map<String, Object> data;

    public BizException(ErrorCode errorCode, Object... args) {
        this(errorCode, MessageTemplate.bind(errorCode.getMessageTemplate(), args));
    }

    private BizException(ErrorCode errorCode, Map<String, Object> data) {
        super(MessageTemplate.render(errorCode.getMessageTemplate(), data));
        this.errorCode = errorCode;
        this.data = data;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    /** 文案变量；没有变量时为空 Map。 */
    public Map<String, Object> getData() {
        return data;
    }
}
