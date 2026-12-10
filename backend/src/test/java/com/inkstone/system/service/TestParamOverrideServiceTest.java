package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import com.inkstone.support.MutableClock;
import com.inkstone.system.domain.TechParamOverride;
import com.inkstone.system.dto.OverrideParamResponse;
import com.inkstone.system.mapper.ParamMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** API-398 校验与技术参数分支（sys_param 分支在真实数据库上验证，见 TestSupportIT）。 */
class TestParamOverrideServiceTest {

    private final ParamMapper mapper = mock(ParamMapper.class);
    private final TechParamService techParamService = mock(TechParamService.class);
    private final TestParamOverrideService service = new TestParamOverrideService(
            mapper, mock(ParamService.class), techParamService, MutableClock.at("2026-11-21T14:35:12"));

    @ParameterizedTest(name = "{0} item={1} → {3}")
    @CsvSource(
            nullValues = "null",
            value = {
                "P-10, ttl, ttl, P10_TTL",
                "P-10, resend_interval, resend_interval, P10_RESEND_INTERVAL",
                "P-10, daily_limit, daily_limit, P10_DAILY_LIMIT",
                "P-11, null, lock_duration, P11_LOCK_DURATION",
                "P-11, lock_duration, lock_duration, P11_LOCK_DURATION",
                "P-11, max_failures, max_failures, P11_MAX_FAILURES",
                "P-13, null, null, P13",
                "P-14, null, null, P14",
                "P-15, null, null, P15",
                "P-16, null, null, P16",
                "P-17, null, null, P17"
            })
    @DisplayName("API-398 V1.7 技术参数按 item 写入对应的进程内覆盖项，响应回显生效的 item（P-11 缺省 lock_duration）")
    void overridesTechParamItem(String code, String item, String echoedItem, TechParamOverride target) {
        assertThat(service.override(code, "2", item)).isEqualTo(new OverrideParamResponse(code, echoedItem, "2"));

        verify(techParamService).override(target, 2);
        verifyNoInteractions(mapper);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.5", "01", "2 ", "abc", "1234567890"})
    @DisplayName("API-398 只接受正整数，否则 40001 field = param_value")
    void rejectsNonPositiveInteger(String value) {
        assertFieldError(() -> service.override("P-02", value, null), "param_value", FieldErrorItem.INVALID);
    }

    @Test
    @DisplayName("API-398 缺少 param_value → 40001 REQUIRED")
    void requiresValue() {
        assertFieldError(() -> service.override("P-02", null, null), "param_value", FieldErrorItem.REQUIRED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"P-07", "P-12", "P-18", "P-19", "P-00", "p-01", "X"})
    @DisplayName("API-398 V1.7 不可覆盖的编码（P-07 随 P-03、P-12 / P-18 只经 API-400）→ 40001 field = code")
    void rejectsUnknownCode(String code) {
        assertFieldError(() -> service.override(code, "2", null), "code", FieldErrorItem.INVALID_ENUM);
        verifyNoInteractions(mapper, techParamService);
    }

    @Test
    @DisplayName("API-398 V1.7 P-10 必须指定 item → 40001 field = item（REQUIRED）")
    void p10RequiresItem() {
        assertFieldError(() -> service.override("P-10", "2", null), "item", FieldErrorItem.REQUIRED);
        verifyNoInteractions(techParamService);
    }

    @ParameterizedTest
    @CsvSource({"P-10, length", "P-10, TTL", "P-11, ttl", "P-13, ttl", "P-02, ttl"})
    @DisplayName("API-398 V1.7 item 不在该参数的子项中（含位数 length）或对不分子项的参数传 item → 40001 field = item")
    void rejectsInvalidItem(String code, String item) {
        assertFieldError(() -> service.override(code, "2", item), "item", FieldErrorItem.INVALID_ENUM);
        verifyNoInteractions(mapper, techParamService);
    }

    private static void assertFieldError(Runnable call, String field, String code) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(BizException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID);
            assertThat(e.getFieldErrors()).singleElement().satisfies(item -> {
                assertThat(item.field()).isEqualTo(field);
                assertThat(item.code()).isEqualTo(code);
            });
        });
    }
}
