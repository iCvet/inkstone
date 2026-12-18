package com.inkstone.integration.storage.local;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.account.domain.LoginMethod;
import com.inkstone.account.service.SessionService;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.MediaSamples;
import java.io.IOException;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

/**
 * dev 的 {@code /files/pub/} 映射与上传请求体上限，经真实的 Tomcat 验证：路径规范化与 multipart 上限由容器处理，MockMvc 不经过。
 *
 * <p>重新声明 {@code @SpringBootTest} 以监听端口，基类的两项属性因此在此重复。
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "inkstone.rate-limit.general.ip-per-minute=1000000",
            "inkstone.scheduler.deadline-scan.auto-startup=false",
            "spring.servlet.multipart.max-file-size=10KB"
        })
@ActiveProfiles(value = "dev", inheritProfiles = false)
class DevPublicFileIT extends IntegrationTestBase {

    private static final byte[] IMAGE = MediaSamples.png(30, 20);
    private static final String BOUNDARY = "it-boundary";

    private final HttpClient http = HttpClient.newHttpClient();

    @Autowired
    private SessionService sessionService;

    @LocalServerPort
    private int port;

    @BeforeAll
    static void writeFiles() throws IOException {
        write("public/dev-it/a.png", IMAGE);
        write("private/dev-it/secret.png", IMAGE);
    }

    @Test
    @DisplayName("T-010 DoD dev 下 /files/pub/ 输出 public/ 中的文件，HEAD 同样可用，带 nosniff")
    void servesPublicFile() throws Exception {
        HttpResponse<byte[]> response = send("GET", "/files/pub/dev-it/a.png");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo(IMAGE);
        assertThat(response.headers().firstValue("Content-Type")).contains("image/png");
        assertThat(response.headers().firstValue("X-Content-Type-Options")).contains("nosniff");

        HttpResponse<byte[]> head = send("HEAD", "/files/pub/dev-it/a.png");
        assertThat(head.statusCode()).isEqualTo(200);
        assertThat(head.body()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "DELETE"})
    @DisplayName("只读：写方法被拒绝，文件不变")
    void isReadOnly(String method) throws Exception {
        assertThat(send(method, "/files/pub/dev-it/a.png").statusCode()).isBetween(400, 499);
        assertThat(FILE_ROOT.resolve("public/dev-it/a.png")).hasBinaryContent(IMAGE);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/files/pub/",
                "/files/pub/dev-it",
                "/files/pub/dev-it/",
                "/files/pub/dev-it/missing.png",
                "/files/pub/../private/dev-it/secret.png",
                "/files/pub/dev-it/../../private/dev-it/secret.png",
                "/files/pub/..%2fprivate/dev-it/secret.png",
                "/files/pub/%2e%2e/private/dev-it/secret.png",
                "/files/pub/..\\private\\dev-it\\secret.png",
                "/files/pub/..;/private/dev-it/secret.png",
                "/files/private/dev-it/secret.png",
                "/private/dev-it/secret.png"
            })
    @DisplayName("NFR-007 不列目录、不可穿越，私有文件不可达")
    void neverLeavesPublicDirectory(String rawPath) throws Exception {
        // 用裸 socket 发送，避免 HTTP 客户端先行规范化路径
        try (Socket socket = new Socket("127.0.0.1", port)) {
            socket.getOutputStream()
                    .write(("GET " + rawPath + " HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n")
                            .getBytes(StandardCharsets.ISO_8859_1));
            String response = new String(socket.getInputStream().readAllBytes(), StandardCharsets.ISO_8859_1);
            assertThat(response).matches("(?s)HTTP/1\\.1 4\\d\\d.*").doesNotContain("\u0089PNG", "a.png");
        }
    }

    @Test
    @DisplayName("NFR-007 public/ 内指向别处的目录链接不可达")
    void rejectsLinkLeavingPublicDirectory() throws Exception {
        Path link = FILE_ROOT.resolve("public/dev-it/link");
        Files.deleteIfExists(link);
        LocalDiskStorageTest.linkDirectory(link, FILE_ROOT.resolve("private/dev-it"));
        assertThat(send("GET", "/files/pub/dev-it/link/secret.png").statusCode())
                .isEqualTo(404);
    }

    @Test
    @DisplayName("REQ-008 请求体超过上限 → 41301；未登录时先返回 40101")
    void requestBodyLimit() throws Exception {
        byte[] content = new byte[20 * 1024];
        assertThat(upload(content, "none").body()).contains("\"code\":40101");

        String token = sessionService
                .open(OperatorType.BUYER, 920_001, LoginMethod.SMS, false, Duration.ofHours(1), null)
                .token();
        HttpResponse<String> tooLarge = upload(content, token);
        assertThat(tooLarge.statusCode()).isEqualTo(413);
        assertThat(tooLarge.body()).contains("\"code\":41301");
    }

    private HttpResponse<String> upload(byte[] content, String sessionToken) throws Exception {
        String head = "--" + BOUNDARY + "\r\nContent-Disposition: form-data; name=\"purpose\"\r\n\r\nCS_IMAGE\r\n"
                + "--" + BOUNDARY
                + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.png\"\r\n\r\n";
        byte[] body = MediaSamples.concat(
                head.getBytes(StandardCharsets.UTF_8),
                content,
                ("\r\n--" + BOUNDARY + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpRequest request = HttpRequest.newBuilder(uri("/api/v1/buyer/files"))
                .header("Content-Type", "multipart/form-data; boundary=" + BOUNDARY)
                .header("Cookie", "INK_B_SID=" + sessionToken)
                .POST(BodyPublishers.ofByteArray(body))
                .build();
        return http.send(request, BodyHandlers.ofString());
    }

    private HttpResponse<byte[]> send(String method, String path) throws Exception {
        return http.send(
                HttpRequest.newBuilder(uri(path))
                        .method(method, BodyPublishers.noBody())
                        .build(),
                BodyHandlers.ofByteArray());
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private static void write(String key, byte[] content) throws IOException {
        Path file = FILE_ROOT.resolve(key);
        Files.createDirectories(file.getParent());
        Files.write(file, content);
    }
}
