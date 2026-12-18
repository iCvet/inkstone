package com.inkstone.common.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 测试辅助路径的唯一判定（api/system.md 第 1 节「测试辅助路径的判定」，coding-standards 7.1「按路径工作的过滤器」）：按
 * {@link RequestPaths} 的规范化路径段比较前三段是否为 {@code api}、{@code v1}、{@code test-support}，不对原始 {@code getRequestURI()}
 * 做字符串前缀比较。令牌过滤器、重置闸门过滤器与通用 IP 限流豁免（T-131）共用本类。含 {@code ;} / {@code %} 的路径另由
 * {@link PathCharacterFilter} 先行拒绝，本判定是第二道防线。
 */
public final class TestSupportPaths {

    private static final List<String> PREFIX = List.of("api", "v1", "test-support");

    private TestSupportPaths() {}

    /** 请求是否属于测试辅助路径 {@code /api/v1/test-support/**}。 */
    public static boolean matches(HttpServletRequest request) {
        return RequestPaths.startsWith(request, PREFIX);
    }
}
