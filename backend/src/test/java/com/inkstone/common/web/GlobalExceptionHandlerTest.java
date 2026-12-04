package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.error.ErrorCode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GlobalExceptionHandlerTest {

    @ParameterizedTest(name = "HTTP {0} → {1}")
    @CsvSource({
        "400, REQUEST_FORMAT_INVALID",
        "401, UNAUTHENTICATED",
        "403, FORBIDDEN",
        "404, NOT_FOUND",
        "405, NOT_FOUND",
        "406, REQUEST_FORMAT_INVALID",
        "409, DATA_CHANGED",
        "413, FILE_TOO_LARGE",
        "415, REQUEST_FORMAT_INVALID",
        "429, TOO_MANY_REQUESTS"
    })
    void mapsSpringClientErrorStatusToCommonCode(int status, ErrorCode expected) {
        assertThat(GlobalExceptionHandler.clientErrorCode(status)).isEqualTo(expected);
    }
}
