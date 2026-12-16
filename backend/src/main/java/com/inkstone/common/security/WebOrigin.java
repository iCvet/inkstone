package com.inkstone.common.security;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** 网页来源（协议 + 主机 + 端口）的规范写法，用于 {@code Origin} / {@code Referer} 与允许清单的精确比对。 */
final class WebOrigin {

    private static final Pattern QUERY_OR_FRAGMENT = Pattern.compile("[?#].*", Pattern.DOTALL);

    private WebOrigin() {}

    /**
     * 取 URL 的来源：协议与主机转小写、省略协议的缺省端口（与浏览器序列化 {@code Origin} 的写法一致），忽略路径与查询串。不是合法的
     * http / https 绝对地址（含 {@code Origin: null}）时为空。
     */
    static Optional<String> of(String url) {
        URI uri;
        try {
            uri = new URI(url.strip());
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
        if (uri.getScheme() == null || uri.getHost() == null) {
            return Optional.empty();
        }
        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        int defaultPort = switch (scheme) {
            case "http" -> 80;
            case "https" -> 443;
            default -> 0;
        };
        if (defaultPort == 0) {
            return Optional.empty();
        }
        String origin = scheme + "://" + uri.getHost().toLowerCase(Locale.ROOT);
        boolean isDefaultPort = uri.getPort() == -1 || uri.getPort() == defaultPort;
        return Optional.of(isDefaultPort ? origin : origin + ":" + uri.getPort());
    }

    /**
     * 取 {@code Referer} 的来源：先去掉查询串与片段——浏览器不转义其中的 {@code |}、<code>{</code> 等字符，{@link URI} 会因此拒绝整个地址。
     * 二者都在主机之后，去掉不影响来源的判定。
     */
    static Optional<String> ofReferer(String referer) {
        return of(QUERY_OR_FRAGMENT.matcher(referer).replaceFirst(""));
    }
}
