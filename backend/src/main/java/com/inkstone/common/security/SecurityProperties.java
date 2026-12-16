package com.inkstone.common.security;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * {@code inkstone.security.*}（architecture.md 6.1 / 6.5）。
 *
 * @param allowedOrigins {@code Origin} 校验的允许清单，按 profile 写在 {@code application-<profile>.yml}；test / demo 含
 *     {@code INKSTONE_PUBLIC_BASE_URL}。缺失、为空或含不是 http / https 地址的项（如该环境变量未设置）时启动失败
 */
@Validated
@ConfigurationProperties("inkstone.security")
public record SecurityProperties(@NotEmpty List<String> allowedOrigins) {

    Set<String> canonicalAllowedOrigins() {
        return allowedOrigins.stream()
                .map(url -> WebOrigin.of(url)
                        .orElseThrow(() -> new IllegalStateException(
                                "inkstone.security.allowed-origins: not an http(s) address: " + url)))
                .collect(Collectors.toUnmodifiableSet());
    }
}
