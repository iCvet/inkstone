package com.inkstone.common.dict;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.error.FieldErrorItem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** 枚举入参白名单转换（R1）：严格按编码，不忽略大小写、不接受下标。 */
class DictEnumsTest {

    enum Level implements DictEnum {
        LOW,
        HIGH;

        @Override
        public String label() {
            return name();
        }
    }

    enum Param implements DictEnum {
        P_01;

        @Override
        public String code() {
            return "P-01";
        }

        @Override
        public String label() {
            return "待支付时限";
        }
    }

    @Test
    @DisplayName("按编码查找；编码覆盖时按覆盖后的编码")
    void findsByCode() {
        assertThat(DictEnums.find(Level.class, "HIGH")).contains(Level.HIGH);
        assertThat(DictEnums.find(Param.class, "P-01")).contains(Param.P_01);
        assertThat(DictEnums.find(Param.class, "P_01")).isEmpty();
        assertThat(DictEnums.find(Level.class, null)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"high", "High", "0", "1", " HIGH", "UNKNOWN"})
    @DisplayName("不在白名单（含小写、下标、前后空格）→ 40001 INVALID_ENUM")
    void rejectsUnknown(String code) {
        assertThatThrownBy(() -> DictEnums.fromCode(Level.class, code, "level"))
                .isInstanceOfSatisfying(BizException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PARAM_INVALID);
                    assertThat(e.getFieldErrors())
                            .containsExactly(new FieldErrorItem(
                                    "level", FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID));
                });
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("缺失或空白 → 40001 REQUIRED")
    void rejectsMissing(String code) {
        assertThatThrownBy(() -> DictEnums.fromCode(Level.class, code, "level"))
                .isInstanceOfSatisfying(
                        BizException.class,
                        e -> assertThat(e.getFieldErrors())
                                .extracting(FieldErrorItem::code)
                                .containsExactly(FieldErrorItem.REQUIRED));
    }

    @Test
    @DisplayName("合法编码返回枚举")
    void accepts() {
        assertThat(DictEnums.fromCode(Level.class, "LOW", "level")).isEqualTo(Level.LOW);
    }
}
