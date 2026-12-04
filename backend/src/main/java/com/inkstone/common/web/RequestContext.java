package com.inkstone.common.web;

import org.slf4j.MDC;

/** 日志上下文（MDC）键与当前请求 ID（architecture.md 6.3：每行日志带 request_id、端、账号 ID）。 */
public final class RequestContext {

    /** 请求 ID。 */
    public static final String MDC_REQUEST_ID = "request_id";

    /** 端：buyer / merchant / ops / common / callback / test-support。 */
    public static final String MDC_CLIENT = "client";

    /** 当前账号 ID，由鉴权拦截器设置。 */
    public static final String MDC_ACCOUNT_ID = "account_id";

    private RequestContext() {}

    public static String currentRequestId() {
        return MDC.get(MDC_REQUEST_ID);
    }
}
