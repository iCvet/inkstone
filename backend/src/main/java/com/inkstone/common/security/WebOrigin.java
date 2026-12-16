package com.inkstone.common.security;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;

/** 网页来源（协议 + 主机 + 端口）的规范写法，用于 {@code Origin} / {@code Referer} 与允许清单的精确比对。 */
final class WebOrigin {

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
}
