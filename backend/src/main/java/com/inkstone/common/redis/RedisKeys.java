package com.inkstone.common.redis;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.core.env.Environment;

/**
 * Redis 键构造（architecture.md 3.9.4、coding-standards 7.2-2）：键名统一 {@code ink:{env}:{模块}:{用途}:{标识}}，业务代码只经这里
 * 生成，不手拼前缀。{@code {env}} 取当前 Spring profile（dev / test / demo，不另设环境变量）；API-397 按 {@code ink:test:*}
 * 删除依赖此前缀。过期时间由各能力实现统一设置（每个键都带 TTL）。
 */
public final class RedisKeys {

    /** 键名前缀。 */
    public static final String ROOT = "ink";

    /** 可作为 {@code {env}} 的 profile。 */
    public static final List<String> ENV_PROFILES = List.of("dev", "test", "demo");

    /** 未激活上述 profile 时（如单元测试）使用的 {@code {env}}。 */
    public static final String DEFAULT_ENV = "default";

    private static final Pattern SEGMENT = Pattern.compile("[A-Za-z0-9_-]+");

    private final String env;

    public RedisKeys(String env) {
        if (!SEGMENT.matcher(Objects.requireNonNull(env, "env")).matches()) {
            throw new IllegalArgumentException("invalid redis env: " + env);
        }
        this.env = env;
    }

    /** 从激活的 profile 中取 dev / test / demo；同时激活多个视为配置错误。 */
    public static RedisKeys fromEnvironment(Environment environment) {
        List<String> envs = Arrays.stream(environment.getActiveProfiles())
                .filter(ENV_PROFILES::contains)
                .distinct()
                .toList();
        if (envs.size() > 1) {
            throw new IllegalStateException("only one of " + ENV_PROFILES + " may be active, got " + envs);
        }
        return new RedisKeys(envs.isEmpty() ? DEFAULT_ENV : envs.get(0));
    }

    public String env() {
        return env;
    }

    /**
     * 生成键：{@code ink:{env}:{module}:{parts…}}。模块与用途段只允许字母、数字、下划线与连字符；最后一段为标识，可含冒号（如 IPv6
     * 地址），不能为空。
     *
     * @param module 模块（如 {@code guide}、{@code idem}、{@code bizno}、{@code rl}）
     * @param parts 用途与标识，至少一段
     */
    public String key(String module, String... parts) {
        if (parts.length == 0) {
            throw new IllegalArgumentException("redis key needs at least one part after module");
        }
        StringBuilder key =
                new StringBuilder(ROOT).append(':').append(env).append(':').append(segment(module));
        for (int i = 0; i < parts.length; i++) {
            String part = Objects.requireNonNull(parts[i], "key part");
            key.append(':').append(i == parts.length - 1 ? identifier(part) : segment(part));
        }
        return key.toString();
    }

    /** 本环境某模块下全部键的匹配模式（只供测试辅助清理，如 API-406 删除通用限流计数），业务路径禁止遍历。 */
    public String pattern(String module, String... parts) {
        return key(module, parts) + "*";
    }

    private static String segment(String value) {
        if (!SEGMENT.matcher(value).matches()) {
            throw new IllegalArgumentException("invalid redis key segment: " + value);
        }
        return value;
    }

    private static String identifier(String value) {
        if (value.isEmpty() || value.chars().anyMatch(c -> c <= ' ' || c == '*' || c == '?' || c == '[')) {
            throw new IllegalArgumentException("invalid redis key identifier");
        }
        return value;
    }
}
