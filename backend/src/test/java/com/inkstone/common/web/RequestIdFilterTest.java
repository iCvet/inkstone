package com.inkstone.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RequestIdFilterTest {

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource(
            nullValues = "null",
            value = {
                "/api/v1/buyer/orders, buyer",
                "/api/v1/merchant/orders/1, merchant",
                "/api/v1/ops, ops",
                "/api/v1/common/regions, common",
                "/api/v1/callbacks/alipay, callback",
                "/api/v1/test-support/reset, test-support",
                "/api/v1/unknown/x, null",
                "/actuator/health, null"
            })
    void resolvesClientFromPathPrefix(String path, String expected) {
        assertThat(RequestIdFilter.resolveClient(path)).isEqualTo(expected);
    }
}
