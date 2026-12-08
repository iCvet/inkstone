package com.inkstone.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class RedisKeysTest {

    @Test
    @DisplayName("architecture.md 3.9.4 键名 ink:{env}:{模块}:{用途}:{标识}，env 取自当前 profile")
    void buildsKeysWithProfileEnv() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("test");
        RedisKeys keys = RedisKeys.fromEnvironment(environment);

        assertThat(keys.key("idem", "buyer", "123", "0f8e7a1c-2b3d-4e5f-8a9b-0c1d2e3f4a5b"))
                .isEqualTo("ink:test:idem:buyer:123:0f8e7a1c-2b3d-4e5f-8a9b-0c1d2e3f4a5b");
        assertThat(keys.key("bizno", "SH", "20261125093000")).isEqualTo("ink:test:bizno:SH:20261125093000");
        assertThat(keys.key("rl", "general", "2001:db8:0:0:0:0:0:1"))
                .isEqualTo("ink:test:rl:general:2001:db8:0:0:0:0:0:1");
        assertThat(keys.pattern("rl", "general")).isEqualTo("ink:test:rl:general*");
    }

    @Test
    @DisplayName("未激活 dev / test / demo 时 env 为 default；同时激活多个为配置错误")
    void resolvesEnvFromProfiles() {
        MockEnvironment none = new MockEnvironment();
        none.setActiveProfiles("local");
        assertThat(RedisKeys.fromEnvironment(none).env()).isEqualTo(RedisKeys.DEFAULT_ENV);

        MockEnvironment demo = new MockEnvironment();
        demo.setActiveProfiles("demo", "other");
        assertThat(RedisKeys.fromEnvironment(demo).env()).isEqualTo("demo");

        MockEnvironment both = new MockEnvironment();
        both.setActiveProfiles("dev", "test");
        assertThatThrownBy(() -> RedisKeys.fromEnvironment(both)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("模块 / 用途段只允许字母数字下划线连字符，标识不能为空或含通配符、空白")
    void rejectsInvalidSegments() {
        RedisKeys keys = new RedisKeys("test");
        assertThatThrownBy(() -> keys.key("a:b", "x")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> keys.key("guide")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> keys.key("guide", "rl", "")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> keys.key("guide", "rl", "a*")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> keys.key("guide", "rl", "a b")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RedisKeys("te:st")).isInstanceOf(IllegalArgumentException.class);
    }
}
