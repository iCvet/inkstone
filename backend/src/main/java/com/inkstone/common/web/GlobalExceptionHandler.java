package com.inkstone.common.web;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.metadata.ConstraintDescriptor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理（coding-standards 4.1、api.md 第 2 节）：业务异常 → 对应码；参数校验 → 40001 + 字段级 errors；
 * 未预期异常 → 50000，记录完整堆栈但响应不含任何内部信息。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 字段错误码：必填类约束 → REQUIRED，长度约束 → LENGTH，其余 → INVALID（各接口另有专用码时由自定义约束给出）。 */
    static final String FIELD_REQUIRED = "REQUIRED";

    static final String FIELD_LENGTH = "LENGTH";
    static final String FIELD_INVALID = "INVALID";

    private static final String MESSAGE_REQUIRED = "不能为空";
    private static final String MESSAGE_INVALID = "格式不正确";

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final Set<String> REQUIRED_CONSTRAINTS = Set.of("NotNull", "NotBlank", "NotEmpty");
    private static final Set<String> LENGTH_CONSTRAINTS = Set.of("Size", "Length");
    private static final Pattern CAMEL_BOUNDARY = Pattern.compile("([a-z0-9])([A-Z])");

    private final ApiResponses apiResponses;

    public GlobalExceptionHandler(ApiResponses apiResponses) {
        this.apiResponses = apiResponses;
    }

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Object>> handleBiz(BizException ex) {
        Map<String, Object> data = ex.getData().isEmpty() ? null : ex.getData();
        return respond(ex.getErrorCode(), ex.getMessage(), data, null);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Object>> handleBind(BindException ex) {
        List<ApiResponse.FieldErrorItem> errors = new ArrayList<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.add(new ApiResponse.FieldErrorItem(
                    toSnakeCase(fieldError.getField()),
                    fieldCode(fieldError.getCode()),
                    fieldError.getDefaultMessage()));
        }
        ex.getBindingResult()
                .getGlobalErrors()
                .forEach(error -> errors.add(new ApiResponse.FieldErrorItem(
                        toSnakeCase(error.getObjectName()), fieldCode(error.getCode()), error.getDefaultMessage())));
        return paramInvalid(errors);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethodValidation(HandlerMethodValidationException ex) {
        List<ApiResponse.FieldErrorItem> errors = new ArrayList<>();
        ex.getParameterValidationResults().forEach(result -> {
            String field = toSnakeCase(result.getMethodParameter().getParameterName());
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                String[] codes = error.getCodes();
                String constraint = codes == null || codes.length == 0 ? null : codes[codes.length - 1];
                errors.add(new ApiResponse.FieldErrorItem(field, fieldCode(constraint), error.getDefaultMessage()));
            }
        });
        return paramInvalid(errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleConstraintViolation(ConstraintViolationException ex) {
        List<ApiResponse.FieldErrorItem> errors = new ArrayList<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            String path = violation.getPropertyPath().toString();
            String field = path.substring(path.lastIndexOf('.') + 1);
            ConstraintDescriptor<?> descriptor = violation.getConstraintDescriptor();
            String constraint = descriptor.getAnnotation().annotationType().getSimpleName();
            errors.add(
                    new ApiResponse.FieldErrorItem(toSnakeCase(field), fieldCode(constraint), violation.getMessage()));
        }
        return paramInvalid(errors);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Object>> handleMissingParameter(MissingServletRequestParameterException ex) {
        return paramInvalid(
                List.of(new ApiResponse.FieldErrorItem(ex.getParameterName(), FIELD_REQUIRED, MESSAGE_REQUIRED)));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiResponse<Object>> handleMissingHeader(MissingRequestHeaderException ex) {
        return paramInvalid(
                List.of(new ApiResponse.FieldErrorItem(ex.getHeaderName(), FIELD_REQUIRED, MESSAGE_REQUIRED)));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return paramInvalid(List.of(new ApiResponse.FieldErrorItem(ex.getName(), FIELD_INVALID, MESSAGE_INVALID)));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, HttpMediaTypeNotSupportedException.class})
    public ResponseEntity<ApiResponse<Object>> handleUnreadable(Exception ex) {
        log.debug("request format invalid: {}", ex.getMessage());
        return respond(ErrorCode.REQUEST_FORMAT_INVALID);
    }

    @ExceptionHandler({
        NoResourceFoundException.class,
        NoHandlerFoundException.class,
        HttpRequestMethodNotSupportedException.class
    })
    public ResponseEntity<ApiResponse<Object>> handleNotFound(Exception ex) {
        return respond(ErrorCode.NOT_FOUND);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleUnexpected(Exception ex) {
        // 未单独处理的 Spring MVC 异常（缺 Cookie、不可接受的媒体类型、缺 multipart 部分等）带有 4xx 状态，
        // 属于客户端问题：按状态映射到通用码并记 WARN，不按 50000 告警
        if (ex instanceof ErrorResponse errorResponse
                && errorResponse.getStatusCode().is4xxClientError()) {
            ErrorCode errorCode = clientErrorCode(errorResponse.getStatusCode().value());
            log.warn(
                    "client error {} mapped to {}: {}",
                    errorResponse.getStatusCode().value(),
                    errorCode.getCode(),
                    ex.getMessage());
            return respond(errorCode);
        }
        log.error("unexpected error", ex);
        return respond(ErrorCode.SYSTEM_ERROR);
    }

    /** Spring MVC 4xx 状态 → 通用错误码（api.md 2.2）；没有对应通用码的 4xx 归为请求格式错误。 */
    static ErrorCode clientErrorCode(int status) {
        return switch (status) {
            case 401 -> ErrorCode.UNAUTHENTICATED;
            case 403 -> ErrorCode.FORBIDDEN;
            case 404, 405 -> ErrorCode.NOT_FOUND;
            case 409 -> ErrorCode.DATA_CHANGED;
            case 413 -> ErrorCode.FILE_TOO_LARGE;
            case 429 -> ErrorCode.TOO_MANY_REQUESTS;
            default -> ErrorCode.REQUEST_FORMAT_INVALID;
        };
    }

    static String toSnakeCase(String name) {
        if (name == null) {
            return null;
        }
        return CAMEL_BOUNDARY.matcher(name).replaceAll("$1_$2").toLowerCase(Locale.ROOT);
    }

    static String fieldCode(String constraint) {
        if (constraint == null) {
            return FIELD_INVALID;
        }
        if (REQUIRED_CONSTRAINTS.contains(constraint)) {
            return FIELD_REQUIRED;
        }
        if (LENGTH_CONSTRAINTS.contains(constraint)) {
            return FIELD_LENGTH;
        }
        return FIELD_INVALID;
    }

    private ResponseEntity<ApiResponse<Object>> paramInvalid(List<ApiResponse.FieldErrorItem> errors) {
        return respond(ErrorCode.PARAM_INVALID, ErrorCode.PARAM_INVALID.getMessageTemplate(), null, errors);
    }

    private ResponseEntity<ApiResponse<Object>> respond(ErrorCode errorCode) {
        return respond(errorCode, errorCode.getMessageTemplate(), null, null);
    }

    private ResponseEntity<ApiResponse<Object>> respond(
            ErrorCode errorCode, String message, Object data, List<ApiResponse.FieldErrorItem> errors) {
        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(apiResponses.failure(errorCode, message, data, errors));
    }
}
