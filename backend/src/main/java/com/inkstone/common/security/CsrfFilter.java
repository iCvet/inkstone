package com.inkstone.common.security;

import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.web.ApiResponses;
import com.inkstone.common.web.TestSupportPaths;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

/**
 * 写操作的 CSRF 防护（api.md 1.3「CSRF」、architecture.md 6.1「{@code Origin} 校验口径」），只作用于 {@code /api/v1/{端}/**} 的
 * POST / PUT / PATCH / DELETE：
 *
 * <ol>
 *   <li>请求来源：带 {@code Origin} 时与允许清单精确比对（{@code null} 不在清单内），没有时比对 {@code Referer} 的来源，二者都没有时放行
 *       （非浏览器客户端）；不符返回 40301；
 *   <li>{@code Content-Type} 只接受 {@code application/json} 与 {@code multipart/form-data}，其他类型 40002；没有请求体的请求可以
 *       不带。
 * </ol>
 *
 * <p>端按 {@link TestSupportPaths#segments} 的规范化路径段判定（coding-standards 7.1），{@code callbacks}（验签）与
 * {@code test-support}（令牌）不在校验范围。
 */
public class CsrfFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(CsrfFilter.class);
    private static final List<String> API_PREFIX = List.of("api", "v1");
    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final Set<String> clients;
    private final Set<String> allowedOrigins;
    private final ApiResponses apiResponses;
    private final JsonMapper jsonMapper;

    /**
     * @param clients 校验的端（路径第三段，如 {@code buyer}）
     * @param allowedOrigins 允许的来源（{@link WebOrigin} 的规范写法）
     */
    CsrfFilter(Set<String> clients, Set<String> allowedOrigins, ApiResponses apiResponses, JsonMapper jsonMapper) {
        this.clients = Set.copyOf(clients);
        this.allowedOrigins = Set.copyOf(allowedOrigins);
        this.apiResponses = apiResponses;
        this.jsonMapper = jsonMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!WRITE_METHODS.contains(request.getMethod())) {
            return true;
        }
        List<String> segments = TestSupportPaths.segments(request);
        return segments.size() <= API_PREFIX.size()
                || !segments.subList(0, API_PREFIX.size()).equals(API_PREFIX)
                || !clients.contains(segments.get(API_PREFIX.size()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!isOriginAllowed(request)) {
            reject(response, ErrorCode.FORBIDDEN);
        } else if (!isContentTypeAccepted(request)) {
            reject(response, ErrorCode.REQUEST_FORMAT_INVALID);
        } else {
            chain.doFilter(request, response);
        }
    }

    private boolean isOriginAllowed(HttpServletRequest request) {
        String header = HttpHeaders.ORIGIN;
        String source = request.getHeader(header);
        String origin;
        if (source != null) {
            origin = WebOrigin.of(source).orElse(null);
        } else {
            header = HttpHeaders.REFERER;
            source = request.getHeader(header);
            if (source == null) {
                return true;
            }
            origin = WebOrigin.ofReferer(source).orElse(null);
        }
        if (origin != null && allowedOrigins.contains(origin)) {
            return true;
        }
        // Referer 可能带查询参数，只记录其来源
        log.warn(
                "write request rejected: {} not allowed: {}, {} {}",
                header,
                header.equals(HttpHeaders.ORIGIN) ? source : origin,
                request.getMethod(),
                request.getRequestURI());
        return false;
    }

    private static boolean isContentTypeAccepted(HttpServletRequest request) {
        String contentType = request.getContentType();
        if (contentType == null) {
            return true;
        }
        try {
            MediaType mediaType = MediaType.parseMediaType(contentType);
            return mediaType.equalsTypeAndSubtype(MediaType.APPLICATION_JSON)
                    || mediaType.equalsTypeAndSubtype(MediaType.MULTIPART_FORM_DATA);
        } catch (InvalidMediaTypeException e) {
            return false;
        }
    }

    private void reject(HttpServletResponse response, ErrorCode errorCode) throws IOException {
        response.setStatus(errorCode.getHttpStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        jsonMapper.writeValue(
                response.getOutputStream(),
                apiResponses.failure(errorCode, errorCode.getMessageTemplate(), null, null));
    }
}
