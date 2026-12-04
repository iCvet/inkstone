package com.inkstone.common.error;

import org.springframework.http.HttpStatus;

/**
 * 错误码：错误码 → HTTP 状态 → 统一文案的唯一来源（api.md 第 2 节，R3）。
 *
 * <p>此处只登记通用错误码（api.md 2.2）；各模块错误码由 T-004 按分册补齐。文案中的 {@code {变量}}
 * 由 {@link BizException} 的参数按出现顺序填充，变量值同时放进响应 data。
 */
public enum ErrorCode {
    PARAM_INVALID(40001, HttpStatus.BAD_REQUEST, "参数校验失败"),
    REQUEST_FORMAT_INVALID(40002, HttpStatus.BAD_REQUEST, "请求格式错误"),
    UNAUTHENTICATED(40101, HttpStatus.UNAUTHORIZED, "请先登录"),
    SESSION_EXPIRED(40102, HttpStatus.UNAUTHORIZED, "登录已过期，请重新登录"),
    FORBIDDEN(40301, HttpStatus.FORBIDDEN, "无权限访问"),
    MERCHANT_NOT_APPROVED(40302, HttpStatus.FORBIDDEN, "入驻申请审核通过后开通"),
    SHOP_FROZEN(40303, HttpStatus.FORBIDDEN, "店铺已冻结，暂不能使用该功能"),
    NOT_FOUND(40401, HttpStatus.NOT_FOUND, "请求的内容不存在"),
    DATA_CHANGED(40901, HttpStatus.CONFLICT, "数据已变化，请刷新后重试"),
    REQUEST_IN_PROGRESS(40902, HttpStatus.CONFLICT, "请求正在处理中，请勿重复提交"),
    FILE_TOO_LARGE(41301, HttpStatus.CONTENT_TOO_LARGE, "文件过大"),
    TOO_MANY_REQUESTS(42901, HttpStatus.TOO_MANY_REQUESTS, "操作太频繁，请稍后再试"),
    SYSTEM_ERROR(50000, HttpStatus.INTERNAL_SERVER_ERROR, "系统繁忙，请稍后重试"),
    SERVICE_UNAVAILABLE(50301, HttpStatus.SERVICE_UNAVAILABLE, "服务暂不可用，请稍后重试");

    private final int code;
    private final HttpStatus httpStatus;
    private final String messageTemplate;

    ErrorCode(int code, HttpStatus httpStatus, String messageTemplate) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.messageTemplate = messageTemplate;
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getMessageTemplate() {
        return messageTemplate;
    }
}
