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
import com.inkstone.system.domain.TechParamCode;
import com.inkstone.system.mapper.ParamMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** API-398 校验与技术参数分支（sys_param 分支在真实数据库上验证，见 TestSupportIT）。 */
class TestParamOverrideServiceTest {

    private final ParamMapper mapper = mock(ParamMapper.class);
    private final TechParamService techParamService = mock(TechParamService.class);
    private final TestParamOverrideService service = new TestParamOverrideService(
            mapper, mock(ParamService.class), techParamService, MutableClock.at("2026-11-21T14:35:12"));

    @Test
    @DisplayName("API-398 P-10～P-18 写入进程内覆盖值，响应回显编码与值")
    void overridesTechParam() {
        assertThat(service.override("P-11", "1")).satisfies(r -> {
            assertThat(r.code()).isEqualTo("P-11");
            assertThat(r.paramValue()).isEqualTo("1");
        });

        verify(techParamService).override(TechParamCode.P11, 1);
        verifyNoInteractions(mapper);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.5", "01", "2 ", "abc", "1234567890"})
    @DisplayName("API-398 只接受正整数（整数分钟），否则 40001 field = param_value")
    void rejectsNonPositiveInteger(String value) {
        assertFieldError(() -> service.override("P-02", value), "param_value", FieldErrorItem.INVALID);
    }

    @Test
    @DisplayName("API-398 缺少 param_value → 40001 REQUIRED")
    void requiresValue() {
        assertFieldError(() -> service.override("P-02", null), "param_value", FieldErrorItem.REQUIRED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"P-07", "P-19", "P-00", "p-01", "X"})
    @DisplayName("API-398 code 不是可覆盖的参数（P-07 随 P-03）→ 40001 field = code")
    void rejectsUnknownCode(String code) {
        assertFieldError(() -> service.override(code, "2"), "code", FieldErrorItem.INVALID_ENUM);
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
