package com.inkstone.integration;

/**
 * 外部能力调用失败（超时、不可用、验签失败，coding-standards 4.1）：由适配器抛出，业务 service 转为本模块的 {@code MM5xx} 错误码；
 * 消息只写日志，不返回给用户，因此不得包含密钥、验证码与完整手机号。
 */
public class ExternalServiceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ExternalServiceException(String message) {
        super(message);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
