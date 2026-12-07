package com.inkstone.common.web;

import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Component;

/** 组装统一响应：填充请求 ID 与服务器时间。 */
@Component
public class ApiResponses {

    private final Clock clock;

    public ApiResponses(Clock clock) {
        this.clock = clock;
    }

    public <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(ApiResponse.SUCCESS_CODE, ApiResponse.SUCCESS_MESSAGE, data, null, requestId(), now());
    }

    public ApiResponse<Object> failure(ErrorCode errorCode, String message, Object data, List<FieldErrorItem> errors) {
        return new ApiResponse<>(errorCode.getCode(), message, data, errors, requestId(), now());
    }

    private String requestId() {
        return RequestContext.currentRequestId();
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }
}
