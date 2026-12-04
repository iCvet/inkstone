package com.inkstone.common.web;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.AbstractJacksonHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/** controller 返回业务对象，由此统一包装为 {@link ApiResponse}（coding-standards 6-5）。只作用于本项目的 controller。 */
@RestControllerAdvice(basePackages = "com.inkstone")
public class ApiResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    private final ApiResponses apiResponses;

    public ApiResponseBodyAdvice(ApiResponses apiResponses) {
        this.apiResponses = apiResponses;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return AbstractJacksonHttpMessageConverter.class.isAssignableFrom(converterType);
    }

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request,
            ServerHttpResponse response) {
        if (body instanceof ApiResponse<?>) {
            return body;
        }
        return apiResponses.success(body);
    }
}
