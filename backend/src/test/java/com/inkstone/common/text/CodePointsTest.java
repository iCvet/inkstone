package com.inkstone.common.text;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class CodePointsTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    @DisplayName("NFR-017 扩展区汉字按码点计 1 个字")
    void countsCodePoints() {
        assertThat(CodePoints.length("𠮷")).isEqualTo(1);
        assertThat("𠮷".length()).isEqualTo(2);
        assertThat(CodePoints.length("砚铭𪚥")).isEqualTo(3);
        assertThat(CodePoints.length(null)).isZero();
        assertThat(CodePoints.strippedLength(null)).isZero();
    }

    static Stream<Arguments> blanks() {
        return Stream.of(
                Arguments.of("\u3000端砚\u3000", "端砚", "U+3000 全角空格"),
                Arguments.of("\u00A0端砚\u00A0", "端砚", "U+00A0 不换行空格"),
                Arguments.of("\uFEFF端砚\uFEFF", "端砚", "U+FEFF"),
                Arguments.of("\t\n端砚\r\n\u000B\f ", "端砚", "制表符、换行与 ASCII 空格"),
                Arguments.of("\u2028端砚\u2029", "端砚", "U+2028 / U+2029"),
                Arguments.of("\u2003端 砚\u2009", "端 砚", "Zs 类空格；中间空白保留"),
                Arguments.of("\u200B端砚\u200B", "\u200B端砚\u200B", "U+200B 零宽空格不是空白，保留"),
                Arguments.of("𠮷\u3000", "𠮷", "末尾为扩展区汉字时不截断代理对"),
                Arguments.of("\u3000\u00A0 ", "", "只有空白"));
    }

    @ParameterizedTest(name = "[{index}] {2}")
    @MethodSource("blanks")
    @DisplayName("CR-T-005 建议 8 去首尾空白口径与 JS String.prototype.trim() 相同")
    void stripsLikeEcmaScriptTrim(String raw, String expected, String description) {
        assertThat(CodePoints.strip(raw)).isEqualTo(expected);
    }

    @Test
    void stripKeepsNull() {
        assertThat(CodePoints.strip(null)).isNull();
    }

    @ParameterizedTest(name = "[{index}] {2}")
    @CsvSource(
            delimiter = '|',
            value = {
                "'\u3000端砚\u3000' | true | U+3000 首尾：去除后 2 个字，通过",
                "'\u00A0端砚\u00A0' | true | U+00A0 首尾：去除后 2 个字，通过",
                "'\u3000端\u3000' | false | U+3000 首尾：去除后 1 个字，不足 2",
                "'\u00A0端\u00A0' | false | U+00A0 首尾：去除后 1 个字，不足 2",
                "'𠮷𠮷𠮷𠮷𠮷' | true | 5 个扩展区汉字计 5 个字（UTF-16 为 10）",
                "'𠮷𠮷𠮷𠮷𠮷𠮷' | false | 6 个扩展区汉字超过 5",
                "'\u3000𠮷𠮷𠮷𠮷𠮷\u00A0' | true | 首尾空白不计入上限",
                "'\u3000\u3000' | false | 只有空白计 0 个字"
            })
    @DisplayName("NFR-017 @CodePointLength(min = 2, max = 5)：先去首尾空白（含 U+3000、U+00A0）再按码点计数")
    void annotationStripsThenCounts(String value, boolean valid, String description) {
        assertThat(validator.validate(new Sample(value)).isEmpty()).isEqualTo(valid);
    }

    @Test
    @DisplayName("null 交给 @NotNull / @NotBlank，不由码点长度注解拒绝；失败文案为通用文案")
    void nullPassesAndMessageIsGeneric() {
        assertThat(validator.validate(new Sample(null))).isEmpty();
        Set<ConstraintViolation<Sample>> violations = validator.validate(new Sample("端"));
        assertThat(violations)
                .singleElement()
                .satisfies(v -> assertThat(v.getMessage()).isEqualTo("长度不符合要求"));
    }

    record Sample(@CodePointLength(min = 2, max = 5) String name) {}
}
