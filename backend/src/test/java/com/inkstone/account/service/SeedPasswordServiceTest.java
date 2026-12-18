package com.inkstone.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** 初始密码配置校验（database.md 8.1）：写入的密码必须能在登录页输入，否则应用不启动。写入行为由 {@code SeedPasswordIT} 覆盖。 */
class SeedPasswordServiceTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(
            delimiter = '|',
            value = {
                "运营超过 32 个字 | OPS | 33 | INKSTONE_BOOTSTRAP_OPS_PASSWORD | at most 32 characters",
                "商家超过 64 个字 | MERCHANT | 65 | INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD | at most 64 characters",
            })
    @DisplayName("超过登录接口的长度上限（按码点）→ 启动失败，消息不含密码")
    void rejectsTooLong(String description, String type, int length, String key, String rule) {
        String password = "😀".repeat(length);
        assertThatThrownBy(() -> service(type, password))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(key)
                .hasMessageContaining(rule)
                .hasMessageNotContaining("😀");
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {" it-Pass#1", "it-Pass#1 ", "it-Pass#1\u3000", "\tit-Pass#1"})
    @DisplayName("首尾带空白（含全角空格、制表符）→ 运营 / 商家都启动失败，消息不含密码")
    void rejectsSurroundingWhitespace(String password) {
        for (String type : new String[] {"OPS", "MERCHANT"}) {
            assertThatThrownBy(() -> service(type, password))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("whitespace")
                    .hasMessageNotContaining("it-Pass#1");
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"OPS", "MERCHANT"})
    @DisplayName("长度内但超过 72 字节（25 个汉字 = 75 字节）→ 启动失败；恰好 72 字节通过")
    void rejectsOverBcryptLimit(String type) {
        assertThatThrownBy(() -> service(type, "砚".repeat(25)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("72 bytes")
                .hasMessageNotContaining("砚");
        assertThatCode(() -> service(type, "砚".repeat(24))).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"OPS, 32", "MERCHANT, 64"})
    @DisplayName("恰好达到长度上限可以；未配置或空白视为不写入")
    void acceptsLimitAndBlank(String type, int length) {
        assertThatCode(() -> service(type, "a".repeat(length))).doesNotThrowAnyException();
        assertThatCode(() -> service(type, "")).doesNotThrowAnyException();
        assertThatCode(() -> service(type, "   ")).doesNotThrowAnyException();
        assertThat(SeedPasswordService.SEED_MERCHANT_PHONES).containsExactly("13800000101", "13800000102");
    }

    private static SeedPasswordService service(String type, String password) {
        boolean isOps = type.equals("OPS");
        return new SeedPasswordService(null, null, null, null, isOps ? password : "", isOps ? "" : password);
    }
}
