package com.inkstone.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/** 各 profile 的 {@code Origin} 允许清单（architecture.md 6.1），读真实的 {@code application-<profile>.yml}。 */
class SecurityPropertiesTest {

    private static final String PUBLIC_URL = "https://abcd1234.r2.cpolar.cn";

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(PropertiesConfig.class);

    @Test
    @DisplayName("T-011 DoD dev：三个前端开发服务器（localhost 与 127.0.0.1）与后端 8080")
    void devOrigins() {
        runner.withPropertyValues("spring.profiles.active=dev")
                .run(context -> assertThat(
                                context.getBean(SecurityProperties.class).canonicalAllowedOrigins())
                        .containsExactlyInAnyOrder(
                                "http://localhost:5173",
                                "http://localhost:5174",
                                "http://localhost:5175",
                                "http://127.0.0.1:5173",
                                "http://127.0.0.1:5174",
                                "http://127.0.0.1:5175",
                                "http://localhost:8080"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"test", "demo"})
    @DisplayName("T-011 DoD test / demo：INKSTONE_PUBLIC_BASE_URL（末尾斜杠不影响）与本机 8088")
    void composeOrigins(String profile) {
        runner.withPropertyValues("spring.profiles.active=" + profile, "INKSTONE_PUBLIC_BASE_URL=" + PUBLIC_URL + "/")
                .run(context -> assertThat(
                                context.getBean(SecurityProperties.class).canonicalAllowedOrigins())
                        .containsExactlyInAnyOrder(PUBLIC_URL, "http://localhost:8088", "http://127.0.0.1:8088"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"demo.example.com", "", "ftp://demo.example.com"})
    @DisplayName("清单中有不是 http / https 地址的项：取清单时报错（过滤器 Bean 创建失败，应用不启动）")
    void rejectsInvalidEntry(String url) {
        runner.withPropertyValues("spring.profiles.active=demo", "INKSTONE_PUBLIC_BASE_URL=" + url)
                .run(context -> assertThatThrownBy(
                                () -> context.getBean(SecurityProperties.class).canonicalAllowedOrigins())
                        .isInstanceOf(IllegalStateException.class)
                        .hasMessageContaining("allowed-origins"));
    }

    @Test
    @DisplayName("没有配置允许清单时应用不启动")
    void requiresAllowedOrigins() {
        new ApplicationContextRunner()
                .withUserConfiguration(PropertiesConfig.class)
                .run(context -> assertThat(context).hasFailed());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(SecurityProperties.class)
    static class PropertiesConfig {}
}
