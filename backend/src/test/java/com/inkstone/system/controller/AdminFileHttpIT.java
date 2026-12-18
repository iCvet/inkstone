package com.inkstone.system.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.account.service.SeedPasswordService;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.common.security.SecureTokens;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.MediaSamples;
import com.inkstone.support.SeedAccounts;
import com.inkstone.system.service.FileRefService;
import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 商家 / 运营端上传与私有文件下载经真实 HTTP（T-012 DoD V1.13，CR-T-010 遗留）：真实登录取得会话 Cookie，multipart 由 Tomcat 解析，
 * {@code Origin} 校验在真实过滤器链上执行。
 *
 * <p>重新声明 {@code @SpringBootTest} 以监听端口，基类的两项属性因此在此重复。
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "inkstone.rate-limit.general.ip-per-minute=1000000",
            "inkstone.scheduler.deadline-scan.auto-startup=false",
            SeedAccounts.OPS_PASSWORD_PROPERTY,
            SeedAccounts.MERCHANT_PASSWORD_PROPERTY
        })
class AdminFileHttpIT extends IntegrationTestBase {

    private static final String BOUNDARY = "it-admin-boundary";
    private static final String EVIL_ORIGIN = "https://evil.example.com";

    private final HttpClient http = HttpClient.newHttpClient();
    private final List<Long> uploaded = new ArrayList<>();

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SeedPasswordService seedPasswordService;

    @Autowired
    private FileRefService fileRefService;

    @LocalServerPort
    private int port;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM acc_session");
        jdbc.update("DELETE FROM acc_login_guard");
        seedPasswordService.writeMissing();
    }

    @AfterEach
    void cleanUp() {
        uploaded.forEach(id -> jdbc.update("DELETE FROM sys_file WHERE id = ?", id));
        jdbc.update("DELETE FROM acc_session");
    }

    @Test
    @DisplayName("API-393 商家经真实 HTTP 上传：允许来源成功（私有参考图）；其他来源 40301 且不落库")
    void merchantUploads() throws Exception {
        String token =
                login("/api/v1/merchant/auth/login", merchantLogin(SeedAccounts.MERCHANT_MOSHIZHAI), "INK_M_SID");
        long before = fileCount();

        HttpResponse<String> rejected = upload("merchant", "INK_M_SID", token, "REFERENCE_IMAGE", EVIL_ORIGIN);
        assertThat(rejected.statusCode()).isEqualTo(403);
        assertThat(JsonPath.<Integer>read(rejected.body(), "$.code")).isEqualTo(40301);
        assertThat(fileCount()).isEqualTo(before);

        HttpResponse<String> response = upload("merchant", "INK_M_SID", token, "REFERENCE_IMAGE", PUBLIC_BASE_URL);
        assertThat(response.statusCode()).isEqualTo(200);
        long id = remember(response);
        assertThat(JsonPath.<String>read(response.body(), "$.data.visibility")).isEqualTo("PRIVATE");
        assertThat(jdbc.queryForObject("SELECT uploader_type FROM sys_file WHERE id = ?", String.class, id))
                .isEqualTo("MERCHANT");
    }

    @Test
    @DisplayName("API-393 运营经真实 HTTP 上传知识配图：允许来源成功；其他来源 40301；未登录 40101")
    void opsUploads() throws Exception {
        String token = login("/api/v1/ops/auth/login", opsLogin(), "INK_O_SID");
        long before = fileCount();

        HttpResponse<String> rejected = upload("ops", "INK_O_SID", token, "KNOWLEDGE_IMAGE", EVIL_ORIGIN);
        assertThat(JsonPath.<Integer>read(rejected.body(), "$.code")).isEqualTo(40301);
        assertThat(fileCount()).isEqualTo(before);
        assertThat(JsonPath.<Integer>read(
                        upload("ops", "INK_O_SID", "invalid", "KNOWLEDGE_IMAGE", PUBLIC_BASE_URL)
                                .body(),
                        "$.code"))
                .isEqualTo(40101);

        HttpResponse<String> response = upload("ops", "INK_O_SID", token, "KNOWLEDGE_IMAGE", PUBLIC_BASE_URL);
        assertThat(response.statusCode()).isEqualTo(200);
        remember(response);
        assertThat(JsonPath.<String>read(response.body(), "$.data.visibility")).isEqualTo("PUBLIC");
        assertThat(JsonPath.<String>read(response.body(), "$.data.url")).startsWith("/files/pub/");
    }

    @Test
    @DisplayName("API-394 他人凭签给自己的地址经真实 HTTP 下载商家的私有文件；没有签名 → 26404")
    void othersDownloadWithSignedUrl() throws Exception {
        String merchant =
                login("/api/v1/merchant/auth/login", merchantLogin(SeedAccounts.MERCHANT_MOSHIZHAI), "INK_M_SID");
        HttpResponse<String> response = upload("merchant", "INK_M_SID", merchant, "REFERENCE_IMAGE", PUBLIC_BASE_URL);
        long id = remember(response);

        String ops = login("/api/v1/ops/auth/login", opsLogin(), "INK_O_SID");
        String other =
                login("/api/v1/merchant/auth/login", merchantLogin(SeedAccounts.MERCHANT_QINGSHIJU), "INK_M_SID");
        String opsUrl = signedUrl(id, OperatorType.OPS, 1, ops);
        String otherUrl = signedUrl(id, OperatorType.MERCHANT, 2, other);
        assertThat(opsUrl).startsWith("/api/v1/ops/files/" + id + "/content?");
        assertThat(otherUrl).startsWith("/api/v1/merchant/files/" + id + "/content?");

        for (String[] download : new String[][] {{opsUrl, "INK_O_SID", ops}, {otherUrl, "INK_M_SID", other}}) {
            HttpResponse<byte[]> content = get(download[0], download[1], download[2]);
            assertThat(content.statusCode()).isEqualTo(200);
            assertThat(content.headers().firstValue("Content-Type")).contains("image/png");
            assertThat(content.body()).startsWith((byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G');
        }
        HttpResponse<byte[]> unsigned = get("/api/v1/ops/files/" + id + "/content", "INK_O_SID", ops);
        assertThat(unsigned.statusCode()).isEqualTo(404);
        assertThat(JsonPath.<Integer>read(new String(unsigned.body(), StandardCharsets.UTF_8), "$.code"))
                .isEqualTo(26404);
    }

    // ---- 工具 ----

    private static String merchantLogin(String phone) {
        return "{\"login_method\":\"PASSWORD\",\"phone\":\"%s\",\"password\":\"%s\"}"
                .formatted(phone, SeedAccounts.MERCHANT_PASSWORD);
    }

    private static String opsLogin() {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(SeedAccounts.OPS_ADMIN, SeedAccounts.OPS_PASSWORD);
    }

    /** 经真实 HTTP 登录（带允许的 Origin），返回 Set-Cookie 下发的会话令牌。 */
    private String login(String path, String body, String cookieName) throws Exception {
        HttpResponse<String> response = http.send(
                HttpRequest.newBuilder(uri(path))
                        .header("Content-Type", "application/json")
                        .header("Origin", PUBLIC_BASE_URL)
                        .POST(BodyPublishers.ofString(body))
                        .build(),
                BodyHandlers.ofString());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        String setCookie = response.headers().allValues("Set-Cookie").stream()
                .filter(header -> header.startsWith(cookieName + "="))
                .findFirst()
                .orElseThrow();
        return setCookie.substring(cookieName.length() + 1, setCookie.indexOf(';'));
    }

    private HttpResponse<String> upload(String client, String cookieName, String token, String purpose, String origin)
            throws Exception {
        String head = "--" + BOUNDARY + "\r\nContent-Disposition: form-data; name=\"purpose\"\r\n\r\n" + purpose
                + "\r\n--" + BOUNDARY
                + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n";
        byte[] body = MediaSamples.concat(
                head.getBytes(StandardCharsets.UTF_8),
                MediaSamples.png(60, 40),
                ("\r\n--" + BOUNDARY + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return http.send(
                HttpRequest.newBuilder(uri("/api/v1/" + client + "/files"))
                        .header("Content-Type", "multipart/form-data; boundary=" + BOUNDARY)
                        .header("Cookie", cookieName + "=" + token)
                        .header("Origin", origin)
                        .POST(BodyPublishers.ofByteArray(body))
                        .build(),
                BodyHandlers.ofString());
    }

    private HttpResponse<byte[]> get(String path, String cookieName, String token) throws Exception {
        return http.send(
                HttpRequest.newBuilder(uri(path))
                        .header("Cookie", cookieName + "=" + token)
                        .GET()
                        .build(),
                BodyHandlers.ofByteArray());
    }

    /** 业务模块签给该查看者的地址（API-394 的签名只对此账号有效）。 */
    private String signedUrl(long fileId, OperatorType type, long accountId, String token) {
        CurrentUser viewer = new CurrentUser(type, accountId, SecureTokens.digest(token));
        return fileRefService.findAll(List.of(fileId), viewer).get(fileId).url();
    }

    private long remember(HttpResponse<String> response) {
        long id = JsonPath.<Number>read(response.body(), "$.data.file_id").longValue();
        uploaded.add(id);
        return id;
    }

    private long fileCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM sys_file", Long.class);
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }
}
