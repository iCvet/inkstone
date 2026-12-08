package com.inkstone.common.mask;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MasksTest {

    @Test
    @DisplayName("NFR-008 手机号脱敏为前 3 + **** + 后 4")
    void masksPhone() {
        assertThat(Masks.phone("13800000001")).isEqualTo("138****0001");
        assertThat(Masks.phone(null)).isNull();
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"", "1380000000", "138000000012", "1380000000a", "+8613800000001", "138****0001"})
    @DisplayName("NFR-008 非 11 位数字的值整体遮蔽，不泄露任何一位")
    void hidesNonStandardPhone(String phone) {
        assertThat(Masks.phone(phone)).isEqualTo("****");
    }

    @Test
    @DisplayName("NFR-008 地址只到区县，空的部分跳过，不含详细地址")
    void masksRegion() {
        assertThat(Masks.region("广东省", "肇庆市", "端州区")).isEqualTo("广东省 肇庆市 端州区");
        assertThat(Masks.region("北京市", null, " ")).isEqualTo("北京市");
        assertThat(Masks.region(null, null, null)).isEmpty();
    }

    @Test
    @DisplayName("coding-standards 4.2 日志脱敏：令牌、验证码等只记录有 / 无")
    void redactsSecrets() {
        assertThat(Masks.secret("123456")).isEqualTo(Masks.REDACTED).doesNotContain("123456");
        assertThat(Masks.secret(null)).isNull();
    }
}
