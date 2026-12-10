package com.inkstone.common.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.util.UrlPathHelper;

/**
 * 测试辅助路径的唯一判定（api/system.md 第 1 节「测试辅助路径的判定」，coding-standards 7.1「按路径工作的过滤器」）：按与 Spring MVC
 * 路由匹配一致的规范化路径——去掉各段路径参数（{@code ;…}）、百分号解码、应用上下文内的路径——按<b>路径段</b>比较前三段是否为
 * {@code api}、{@code v1}、{@code test-support}，不对原始 {@code getRequestURI()} 做字符串前缀比较。令牌过滤器、重置闸门过滤器与
 * 通用 IP 限流豁免（T-131）共用本类。含 {@code ;} / {@code %} 的路径另由 {@link PathCharacterFilter} 先行拒绝，本判定是第二道防线。
 */
public final class TestSupportPaths {

    private static final List<String> PREFIX = List.of("api", "v1", "test-support");

    private static final UrlPathHelper PATH_HELPER = new UrlPathHelper();

    static {
        PATH_HELPER.setRemoveSemicolonContent(true);
        PATH_HELPER.setUrlDecode(true);
    }

    private TestSupportPaths() {}

    /** 请求是否属于测试辅助路径 {@code /api/v1/test-support/**}。 */
    public static boolean matches(HttpServletRequest request) {
        List<String> segments = segments(request);
        return segments.size() >= PREFIX.size()
                && segments.subList(0, PREFIX.size()).equals(PREFIX);
    }

    /** 规范化路径的路径段（去路径参数、解码、应用上下文内；忽略空段与 {@code .}，{@code ..} 回退一段）。 */
    public static List<String> segments(HttpServletRequest request) {
        String path = PATH_HELPER.getPathWithinApplication(request);
        List<String> segments = new ArrayList<>();
        for (String segment : path.split("/")) {
            if (segment.isEmpty() || segment.equals(".")) {
                continue;
            }
            if (segment.equals("..")) {
                // 容器若未先行规范化，按目录语义回退一段（宁可多判为测试辅助路径而要求令牌）
                if (!segments.isEmpty()) {
                    segments.remove(segments.size() - 1);
                }
                continue;
            }
            segments.add(segment);
        }
        return segments;
    }
}
