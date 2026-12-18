package com.inkstone.common.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.util.UrlPathHelper;

/**
 * 按路径工作的过滤器共用的路径规范化（coding-standards 7.1「按路径工作的过滤器」、api/system.md 第 1 节）：得到与 Spring MVC 路由匹配一致的
 * 规范化路径——去掉各段路径参数（{@code ;…}）、百分号解码、应用上下文内的路径——再拆成路径段，供调用方按段比较，不对原始
 * {@code getRequestURI()} 做字符串前缀比较。测试辅助路径判定（{@link TestSupportPaths}）、写操作 {@code Origin} 校验等共用本类。含
 * {@code ;} / {@code %} 的路径另由 {@link PathCharacterFilter} 先行拒绝，按段判定是第二道防线。
 */
public final class RequestPaths {

    private static final UrlPathHelper PATH_HELPER = new UrlPathHelper();

    static {
        PATH_HELPER.setRemoveSemicolonContent(true);
        PATH_HELPER.setUrlDecode(true);
    }

    private RequestPaths() {}

    /** 规范化路径的路径段（去路径参数、解码、应用上下文内；忽略空段与 {@code .}，{@code ..} 回退一段）。 */
    public static List<String> segments(HttpServletRequest request) {
        String path = PATH_HELPER.getPathWithinApplication(request);
        List<String> segments = new ArrayList<>();
        for (String segment : path.split("/")) {
            if (segment.isEmpty() || segment.equals(".")) {
                continue;
            }
            if (segment.equals("..")) {
                // 容器若未先行规范化，按目录语义回退一段（与路由匹配的结果一致，宁可多判入受保护的范围）
                if (!segments.isEmpty()) {
                    segments.remove(segments.size() - 1);
                }
                continue;
            }
            segments.add(segment);
        }
        return segments;
    }

    /** 规范化路径是否以 {@code prefix} 这几段开头（逐段精确比较，区分大小写）。 */
    public static boolean startsWith(HttpServletRequest request, List<String> prefix) {
        List<String> segments = segments(request);
        return segments.size() >= prefix.size()
                && segments.subList(0, prefix.size()).equals(prefix);
    }
}
