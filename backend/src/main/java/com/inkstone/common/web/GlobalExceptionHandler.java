package com.inkstone.common.web;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * 全局异常处理（coding-standards 4.1 / 4.1.1、api.md 1.4 与 2.2「框架层错误的归类」）：业务异常 → 对应码与结构化
 * data；参数问题 → 40001 + 字段级 errors（data 一律 null）；未预期异常 → 50000，记录完整堆栈但响应不含任何内部信息。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final Set<String> REQUIRED_CONSTRAINTS = Set.of("NotNull", "NotBlank", "NotEmpty");
    private static final Set<String> LENGTH_CONSTRAINTS = Set.of("Size", "Length");
    private static final Pattern CAMEL_BOUNDARY = Pattern.compile("([a-z0-9])([A-Z])");

    /** 内置约束的缺省文案模板前缀：命中时改用 api.md 1.4 的通用文案，分册自定义的 message 原样输出。 */
    private static final List<String> BUILT_IN_MESSAGE_PREFIXES =
            List.of("{jakarta.validation.constraints.", "{org.hibernate.validator.constraints.");

    private final ApiResponses apiResponses;

    public GlobalExceptionHandler(ApiResponses apiResponses) {
        this.apiResponses = apiResponses;
    }

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Object>> handleBiz(BizException ex) {
        ErrorCode errorCode = ex.getErrorCode();
        if (errorCode == ErrorCode.PARAM_INVALID) {
            return paramInvalid(ex.getFieldErrors());
        }
        Map<String, Object> data = ex.getData();
        checkDataKeys(errorCode, data);
        return respond(errorCode, ex.getMessage(), data.isEmpty() ? null : data, null);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Object>> handleBind(BindException ex) {
        List<FieldErrorItem> errors = new ArrayList<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.add(fromObjectError(toSnakeCase(fieldError.getField()), fieldError));
        }
        for (ObjectError error : ex.getBindingResult().getGlobalErrors()) {
            errors.add(fromObjectError(toSnakeCase(error.getObjectName()), error));
        }
        return paramInvalid(errors);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethodValidation(HandlerMethodValidationException ex) {
        List<FieldErrorItem> errors = new ArrayList<>();
        ex.getParameterValidationResults().forEach(result -> {
            String field = requestName(result.getMethodParameter());
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                if (error instanceof FieldError fieldError) {
                    errors.add(fromObjectError(toSnakeCase(fieldError.getField()), fieldError));
                    continue;
                }
                ConstraintViolation<?> violation = unwrapViolation(result, error);
                if (violation != null) {
                    errors.add(fromViolation(field, violation));
                } else {
                    String[] codes = error.getCodes();
                    String code = fieldCode(codes == null || codes.length == 0 ? null : codes[codes.length - 1]);
                    errors.add(new FieldErrorItem(field, code, FieldErrorItem.defaultMessage(code)));
                }
            }
        });
        return paramInvalid(errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleConstraintViolation(ConstraintViolationException ex) {
        List<FieldErrorItem> errors = new ArrayList<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            String field = null;
            for (Path.Node node : violation.getPropertyPath()) {
                field = node.getName();
            }
            errors.add(fromViolation(toSnakeCase(field), violation));
        }
        return paramInvalid(errors);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Object>> handleMissingParameter(MissingServletRequestParameterException ex) {
        return paramInvalid(List.of(
                new FieldErrorItem(ex.getParameterName(), FieldErrorItem.REQUIRED, FieldErrorItem.MESSAGE_REQUIRED)));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiResponse<Object>> handleMissingHeader(MissingRequestHeaderException ex) {
        return paramInvalid(List.of(
                new FieldErrorItem(ex.getHeaderName(), FieldErrorItem.REQUIRED, FieldErrorItem.MESSAGE_REQUIRED)));
    }

    /** 查询 / 路径参数类型不符（含 @MoneyInput 查询参数格式错误）；目标为枚举时是白名单失败。 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        Class<?> requiredType = ex.getRequiredType();
        String code =
                requiredType != null && requiredType.isEnum() ? FieldErrorItem.INVALID_ENUM : FieldErrorItem.INVALID;
        return paramInvalid(List.of(new FieldErrorItem(ex.getName(), code, FieldErrorItem.MESSAGE_INVALID)));
    }

    /**
     * 请求体不可读：能定位到字段的类型 / 格式错误 → 40001 + JSON 路径；JSON 语法错误、空体、顶层类型不对 → 40002。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Object>> handleUnreadable(HttpMessageNotReadableException ex) {
        MismatchedInputException mismatch = findCause(ex, MismatchedInputException.class);
        if (mismatch != null) {
            String path = jsonPath(mismatch.getPath());
            if (!path.isEmpty()) {
                String code = mismatch instanceof InvalidFormatException invalid
                                && invalid.getTargetType() != null
                                && invalid.getTargetType().isEnum()
                        ? FieldErrorItem.INVALID_ENUM
                        : FieldErrorItem.INVALID;
                return paramInvalid(List.of(new FieldErrorItem(path, code, FieldErrorItem.MESSAGE_INVALID)));
            }
        }
        log.debug("request format invalid: {}", ex.getMessage());
        return respond(ErrorCode.REQUEST_FORMAT_INVALID);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Object>> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        log.warn("upload exceeds limit: {}", ex.getMessage());
        return respond(ErrorCode.FILE_TOO_LARGE);
    }

    /** 405 与路由不存在同一口径（api.md 2.2），不返回 Allow 头。 */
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
        // 未单独处理的 Spring MVC 异常（415、406、缺 Cookie / 路径变量 / multipart 部分等）带有 4xx 状态，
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

    /** 内置约束名 → 字段级错误码（api.md 1.4）；未知约束为 INVALID。 */
    static String fieldCode(String constraint) {
        if (constraint == null) {
            return FieldErrorItem.INVALID;
        }
        if (REQUIRED_CONSTRAINTS.contains(constraint)) {
            return FieldErrorItem.REQUIRED;
        }
        if (LENGTH_CONSTRAINTS.contains(constraint)) {
            return FieldErrorItem.LENGTH;
        }
        return FieldErrorItem.INVALID;
    }

    /** Jackson 异常路径 → JSON 路径（snake_case 名称来自请求体本身，数组下标写作 [n]）。 */
    static String jsonPath(List<JacksonException.Reference> references) {
        StringBuilder path = new StringBuilder();
        for (JacksonException.Reference reference : references) {
            if (reference.getIndex() >= 0) {
                path.append('[').append(reference.getIndex()).append(']');
            } else if (reference.getPropertyName() != null) {
                if (!path.isEmpty()) {
                    path.append('.');
                }
                path.append(reference.getPropertyName());
            }
        }
        return path.toString();
    }

    /** 运行时键一致性检查（4.1.1 规则 4）：只记 ERROR，照常返回业务码，不把 4xx 变成 50000。 */
    private static void checkDataKeys(ErrorCode errorCode, Map<String, Object> data) {
        Set<String> undeclared = new LinkedHashSet<>(data.keySet());
        undeclared.removeAll(errorCode.getDataKeys());
        Set<String> missingPlaceholders = new LinkedHashSet<>(errorCode.getPlaceholders());
        missingPlaceholders.removeAll(data.keySet());
        if (!undeclared.isEmpty() || !missingPlaceholders.isEmpty()) {
            log.error(
                    "error code {} data keys mismatch: undeclared={}, missing placeholders={}",
                    errorCode.getCode(),
                    undeclared,
                    missingPlaceholders);
        }
    }

    private static FieldErrorItem fromObjectError(String field, ObjectError error) {
        if (error.contains(ConstraintViolation.class)) {
            return fromViolation(field, error.unwrap(ConstraintViolation.class));
        }
        String code = fieldCode(error.getCode());
        return new FieldErrorItem(field, code, FieldErrorItem.defaultMessage(code));
    }

    private static FieldErrorItem fromViolation(String field, ConstraintViolation<?> violation) {
        Class<? extends Annotation> constraint =
                violation.getConstraintDescriptor().getAnnotation().annotationType();
        FieldErrorCode declared = constraint.getAnnotation(FieldErrorCode.class);
        String code = declared != null ? declared.value() : fieldCode(constraint.getSimpleName());
        String template = violation.getMessageTemplate();
        boolean builtIn = template != null && BUILT_IN_MESSAGE_PREFIXES.stream().anyMatch(template::startsWith);
        String message = builtIn ? FieldErrorItem.defaultMessage(code) : violation.getMessage();
        return new FieldErrorItem(field, code, message);
    }

    private static ConstraintViolation<?> unwrapViolation(
            ParameterValidationResult result, MessageSourceResolvable error) {
        try {
            return result.unwrap(error, ConstraintViolation.class);
        } catch (IllegalArgumentException notViolation) {
            return null;
        }
    }

    /** 参数在请求中的名字：优先取 @RequestParam / @RequestHeader / @PathVariable 声明的名字。 */
    private static String requestName(MethodParameter parameter) {
        RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
        if (requestParam != null && !requestParam.name().isEmpty()) {
            return requestParam.name();
        }
        RequestHeader requestHeader = parameter.getParameterAnnotation(RequestHeader.class);
        if (requestHeader != null && !requestHeader.name().isEmpty()) {
            return requestHeader.name();
        }
        PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
        if (pathVariable != null && !pathVariable.name().isEmpty()) {
            return pathVariable.name();
        }
        return toSnakeCase(parameter.getParameterName());
    }

    private static <T extends Throwable> T findCause(Throwable ex, Class<T> type) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (type.isInstance(cause)) {
                return type.cast(cause);
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return null;
    }

    private ResponseEntity<ApiResponse<Object>> paramInvalid(List<FieldErrorItem> errors) {
        return respond(ErrorCode.PARAM_INVALID, ErrorCode.PARAM_INVALID.getMessageTemplate(), null, errors);
    }

    private ResponseEntity<ApiResponse<Object>> respond(ErrorCode errorCode) {
        return respond(errorCode, errorCode.getMessageTemplate(), null, null);
    }

    private ResponseEntity<ApiResponse<Object>> respond(
            ErrorCode errorCode, String message, Object data, List<FieldErrorItem> errors) {
        return ResponseEntity.status(errorCode.getHttpStatus())
                .body(apiResponses.failure(errorCode, message, data, errors));
    }
}
