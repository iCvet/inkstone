package com.inkstone.account.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    @DisplayName("BCrypt cost 12、每次加盐不同；只有原密码匹配")
    void hashesWithSalt() {
        String hash = hasher.hash("墨石斋-Pass#1");
        assertThat(hash).startsWith("$2a$12$").isNotEqualTo(hasher.hash("墨石斋-Pass#1"));
        assertThat(hasher.matches("墨石斋-Pass#1", hash)).isTrue();
        assertThat(hasher.matches("墨石斋-pass#1", hash)).isFalse();
        assertThat(hasher.matches(" 墨石斋-Pass#1", hash)).isFalse();
    }

    @Test
    @DisplayName("账号不存在或未设置密码（哈希为 null）：不匹配")
    void nullHashNeverMatches() {
        assertThat(hasher.matches("anything", null)).isFalse();
    }

    @Test
    @DisplayName("超过 72 字节的密码：校验判不匹配（不报错）；生成哈希时拒绝")
    void longPasswords() {
        String longest = "砚".repeat(24);
        String tooLong = longest + "a";
        assertThat(hasher.matches(longest, hasher.hash(longest))).isTrue();
        assertThat(hasher.matches(tooLong, hasher.hash(longest))).isFalse();
        assertThatThrownBy(() -> hasher.hash(tooLong)).isInstanceOf(IllegalArgumentException.class);
    }
}
