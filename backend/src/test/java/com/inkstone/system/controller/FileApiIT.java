package com.inkstone.system.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.inkstone.account.domain.LoginMethod;
import com.inkstone.account.service.SessionService;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.redis.RedisKeys;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.support.ImageParts;
import com.inkstone.support.ImagePixels;
import com.inkstone.support.IntegrationTestBase;
import com.inkstone.support.MediaSamples;
import com.inkstone.support.Mp4Builder;
import com.inkstone.support.Mp4Parts;
import com.inkstone.support.MutableClock;
import com.inkstone.support.PrivacySamples;
import com.inkstone.system.domain.FilePurpose;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.FileUploadRule;
import com.inkstone.system.domain.FileVariant;
import com.inkstone.system.domain.FileVisibility;
import com.inkstone.system.domain.StoredFile;
import com.inkstone.system.dto.FileRef;
import com.inkstone.system.mapper.StoredFileMapper;
import com.inkstone.system.service.FileRefService;
import com.inkstone.system.service.FileReferenceService;
import jakarta.servlet.http.Cookie;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.FileSystemUtils;
import tools.jackson.databind.json.JsonMapper;

/**
 * API-393 / API-394 与业务引用校验的完整链路。买家端使用真实会话；商家、运营端的登录与会话拦截由 T-012 实现，这里直接放入会话拦截器认证后
 * 写入的请求属性。
 */
@AutoConfigureMockMvc
class FileApiIT extends IntegrationTestBase {

    private static final String NOW = "2026-12-16T10:00:00";
    private static final MutableClock CLOCK = MutableClock.at(NOW);

    private static final CurrentUser BUYER = new CurrentUser(OperatorType.BUYER, 910_001, "buyer");
    private static final CurrentUser OTHER_BUYER = new CurrentUser(OperatorType.BUYER, 910_002, "other-buyer");
    private static final CurrentUser MERCHANT = new CurrentUser(OperatorType.MERCHANT, 910_001, "merchant");
    private static final CurrentUser OPS = new CurrentUser(OperatorType.OPS, 910_001, "ops");

    @TestBean
    private Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SessionService sessionService;

    @Autowired
    private StoredFileMapper mapper;

    @Autowired
    private FileRefService fileRefService;

    @Autowired
    private FileReferenceService fileReferenceService;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private RedisKeys redisKeys;

    @BeforeEach
    void setUp() {
        CLOCK.setTo(NOW);
        // 上传按账号限流，窗口按真实时间计算：各用例不共用计数
        redis.delete(redis.keys(redisKeys.pattern("rl", "upload")));
    }

    /** 数据库为全部集成测试共用：只删除本类账号产生的记录。 */
    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM sys_file WHERE uploader_id IN (910001, 910002)");
        jdbc.update("DELETE FROM acc_session WHERE account_id IN (910001, 910002)");
    }

    @Test
    @DisplayName("REQ-008 商家上传商品图：返回公开地址，元数据与去除隐私信息后的文件落库落盘")
    void uploadsPublicImage() throws Exception {
        byte[] image = PrivacySamples.jpeg(MediaSamples.jpeg(1200, 1600), 6, ByteOrder.BIG_ENDIAN);
        ResultActions uploaded = upload(MERCHANT, "PRODUCT_IMAGE", image);
        long id = fileId(uploaded);
        StoredFile file = mapper.selectById(id);
        byte[] saved = Files.readAllBytes(stored(file));
        ImageParts.assertOnlyWhitelisted(saved);
        ImagePixels.assertSame(saved, image);
        uploaded.andExpect(jsonPath("$.data.purpose").value("PRODUCT_IMAGE"))
                .andExpect(jsonPath("$.data.visibility").value("PUBLIC"))
                .andExpect(jsonPath("$.data.url", matchesPattern("/files/pub/2026/12/[0-9a-f]{32}\\.jpg")))
                .andExpect(jsonPath("$.data.mime_type").value("image/jpeg"))
                .andExpect(jsonPath("$.data.size_bytes").value(saved.length))
                .andExpect(jsonPath("$.data.width").value(1600))
                .andExpect(jsonPath("$.data.height").value(1200))
                .andExpect(jsonPath("$.data.duration_sec").isEmpty());

        assertThat(file.getStorageKey()).startsWith("public/2026/12/");
        assertThat(file.getSha256())
                .isEqualTo(HexFormat.of()
                        .formatHex(MessageDigest.getInstance("SHA-256").digest(saved)));
        assertThat(file.isUploadedBy(OperatorType.MERCHANT, 910_001)).isTrue();
        assertThat(file.getReferencedAt()).isNull();
        assertThat(file.getCreatedAt()).isEqualTo(LocalDateTime.parse(NOW));

        FileRef ref = fileRefService.findAll(List.of(id), MERCHANT).get(id);
        String baseUrl = ref.url().replace(".jpg", "");
        assertThat(ref.thumbUrl()).isEqualTo(baseUrl + "_800.jpg");
        assertThat(ref.thumbSmallUrl()).isEqualTo(baseUrl + "_400.jpg");
        Path base = FILE_ROOT.resolve(file.getThumbKey());
        assertThat(width(Files.readAllBytes(Path.of(base + "_800.jpg")))).isEqualTo(800);
        assertThat(width(Files.readAllBytes(Path.of(base + "_400.jpg")))).isEqualTo(400);
    }

    static Stream<FilePurpose> imagePurposes() {
        return Stream.of(FilePurpose.values())
                .filter(purpose -> !FileUploadRule.of(purpose).types().contains(FileType.MP4));
    }

    @ParameterizedTest
    @MethodSource("imagePurposes")
    @DisplayName("REQ-008-AC9 每个图片用途：下载的原图只剩白名单内容，像素与方向不变，两张缩略图不含元数据")
    void sanitizesImagesOfEveryPurpose(FilePurpose purpose) throws Exception {
        FileUploadRule rule = FileUploadRule.of(purpose);
        CurrentUser user = Stream.of(BUYER, MERCHANT, OPS)
                .filter(candidate -> rule.clients().contains(candidate.accountType()))
                .findFirst()
                .orElseThrow();
        byte[] image = PrivacySamples.jpeg(MediaSamples.jpeg(900, 900), 6, ByteOrder.LITTLE_ENDIAN);

        long id = fileId(upload(user, purpose.name(), image));
        byte[] original = downloadVariant(user, id, FileVariant.ORIGINAL);
        ImageParts.assertOnlyWhitelisted(original);
        ImagePixels.assertSame(original, image);
        assertThat(ImageParts.dataOf(original, "E1")).hasSize(1);
        for (FileVariant thumbnail : List.of(FileVariant.THUMB_800, FileVariant.THUMB_400)) {
            byte[] content = downloadVariant(user, id, thumbnail);
            assertThat(ImageParts.of(content))
                    .extracting(ImageParts.Part::type)
                    .containsOnly("E0", "DB", "C0", "C4", "DA", "scan");
        }
    }

    @Test
    @DisplayName("REQ-008-AC8 带方向的 png：宽高按显示方向，方向仍在")
    void uploadsRotatedPng() throws Exception {
        byte[] image = PrivacySamples.png(MediaSamples.png(600, 400), PrivacySamples.pngExif(6));
        long id = fileId(upload(MERCHANT, "DESCRIPTION_IMAGE", image)
                .andExpect(jsonPath("$.data.mime_type").value("image/png"))
                .andExpect(jsonPath("$.data.width").value(400))
                .andExpect(jsonPath("$.data.height").value(600)));
        byte[] original = downloadVariant(MERCHANT, id, FileVariant.ORIGINAL);
        ImageParts.assertOnlyWhitelisted(original);
        assertThat(ImageParts.dataOf(original, "eXIf")).hasSize(1);
        assertThat(width(downloadVariant(MERCHANT, id, FileVariant.THUMB_800))).isEqualTo(400);
    }

    @Test
    @DisplayName("REQ-008-AC11 大小上限按上传的文件判断：恰好 10MB 成功，size_bytes 为保存后的大小；多 1 字节 → 26002")
    void limitsUploadedSize() throws Exception {
        int limit = 10 * 1024 * 1024;
        byte[] image = MediaSamples.jpeg(900, 900);
        upload(MERCHANT, "PRODUCT_IMAGE", PrivacySamples.paddedTo(image, limit))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size_bytes").value(image.length));
        assertError(upload(MERCHANT, "PRODUCT_IMAGE", PrivacySamples.paddedTo(image, limit + 1)), 422, 26002);
    }

    @Test
    @DisplayName("REQ-008-AC10 存储写入失败 → 26501，没有文件与记录；恢复后重新上传成功")
    void leavesNothingWhenStorageFails() throws Exception {
        CLOCK.setTo("2031-05-01T10:00:00");
        byte[] image = PrivacySamples.jpeg(MediaSamples.jpeg(900, 900), 6, ByteOrder.BIG_ENDIAN);
        // 当月目录的位置被一个普通文件占用，因此写不进去。存储目录在多次运行之间保留，先清掉上次留下的
        Path month = FILE_ROOT.resolve("public/2031/05");
        FileSystemUtils.deleteRecursively(month);
        Files.createDirectories(month.getParent());
        Files.createFile(month);
        try {
            assertError(upload(MERCHANT, "PRODUCT_IMAGE", image), 503, 26501);
            assertThat(month).isEmptyFile();
            assertNoRecord(MERCHANT);
        } finally {
            Files.delete(month);
        }
        try {
            long id = fileId(upload(MERCHANT, "PRODUCT_IMAGE", image));
            ImageParts.assertOnlyWhitelisted(downloadVariant(MERCHANT, id, FileVariant.ORIGINAL));
        } finally {
            FileSystemUtils.deleteRecursively(month);
        }
    }

    @Test
    @DisplayName("REQ-008-AC10 截断的 jpg → 26008，没有记录")
    void rejectsTruncatedImage() throws Exception {
        byte[] image = MediaSamples.jpeg(900, 900);
        assertError(upload(MERCHANT, "PRODUCT_IMAGE", Arrays.copyOf(image, image.length - 2)), 422, 26008);
        assertNoRecord(MERCHANT);
    }

    @Test
    @DisplayName("REQ-008 视频 ≤ 3 分钟可上传，超过 → 26005")
    void uploadsVideo() throws Exception {
        upload(MERCHANT, "PRODUCT_VIDEO", MediaSamples.mp4(1280, 720, 180_000))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url", matchesPattern("/files/pub/2026/12/[0-9a-f]{32}\\.mp4")))
                .andExpect(jsonPath("$.data.thumb_url").isEmpty())
                .andExpect(jsonPath("$.data.duration_sec").value(180));

        assertError(upload(MERCHANT, "PRODUCT_VIDEO", MediaSamples.mp4(1280, 720, 180_001)), 422, 26005)
                .andExpect(jsonPath("$.data.max_minutes").value(3))
                .andExpect(jsonPath("$.data.duration_sec").value(181));
    }

    @Test
    @DisplayName("REQ-008-AC12 商品视频：保存的文件长度与上传相同、只剩白名单，音视频样本逐字节相同，旋转、时长与显示宽高不变")
    void sanitizesVideo() throws Exception {
        byte[] video = Mp4Builder.v3().build();
        ResultActions uploaded = upload(MERCHANT, "PRODUCT_VIDEO", video)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.width").value(360))
                .andExpect(jsonPath("$.data.height").value(640))
                .andExpect(jsonPath("$.data.duration_sec").value(3))
                .andExpect(jsonPath("$.data.size_bytes").value(video.length));

        byte[] saved = downloadVariant(MERCHANT, fileId(uploaded), FileVariant.ORIGINAL);
        assertThat(saved).hasSameSizeAs(video);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, video);
        assertThat(Mp4Parts.invariants(saved)).isEqualTo(Mp4Parts.invariants(video));
    }

    @Test
    @DisplayName("REQ-008-AC12 ⑥ 结构损坏的 mp4 → 26008，没有文件与记录")
    void rejectsCorruptedVideo() throws Exception {
        CLOCK.setTo("2031-06-01T10:00:00");
        Path month = FILE_ROOT.resolve("public/2031/06");
        FileSystemUtils.deleteRecursively(month);
        byte[] video = Mp4Builder.v3().build();
        ByteBuffer.wrap(video).putInt(Mp4Parts.offsetOf(video, "mdat"), 0);

        assertError(upload(MERCHANT, "PRODUCT_VIDEO", video), 422, 26008);
        assertNoRecord(MERCHANT);
        assertThat(month).doesNotExist();
    }

    @Test
    @DisplayName("REQ-011 档案配图与参照图可传 webp；参照图为私有")
    void uploadsWebp() throws Exception {
        upload(MERCHANT, "ARCHIVE_IMAGE", MediaSamples.webp(800, 900))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mime_type").value("image/webp"));
        upload(MERCHANT, "REFERENCE_IMAGE", MediaSamples.webp(100, 100))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.data.url", startsWith("/api/v1/merchant/files/")));
    }

    @Test
    @DisplayName("REQ-013 运营上传知识配图；商家不能用该用途 → 26006")
    void knowledgeImageIsOpsOnly() throws Exception {
        upload(OPS, "KNOWLEDGE_IMAGE", MediaSamples.png(300, 200)).andExpect(status().isOk());
        assertError(upload(MERCHANT, "KNOWLEDGE_IMAGE", MediaSamples.png(300, 200)), 422, 26006);
    }

    @Test
    @DisplayName("T-010 DoD 用途不在本端白名单或不存在 → 26006，不带 data；缺少用途 → 40001，缺少文件 → 40002")
    void rejectsUnsupportedPurpose() throws Exception {
        byte[] image = MediaSamples.jpeg(900, 900);
        assertError(upload(BUYER, "PRODUCT_IMAGE", image), 422, 26006)
                .andExpect(jsonPath("$.data").isEmpty());
        assertError(upload(BUYER, "NO_SUCH_PURPOSE", image), 422, 26006);
        assertError(mockMvc.perform(authenticated(multipart(path(BUYER)).file(part(image)), BUYER)), 400, 40001);
        assertError(
                mockMvc.perform(authenticated(multipart(path(BUYER)).param("purpose", "CS_IMAGE"), BUYER)), 400, 40002);
    }

    @Test
    @DisplayName("T-010 DoD 伪装扩展名与 Content-Type 的文件按内容拒绝 → 26001")
    void rejectsDisguisedFile() throws Exception {
        byte[] executable = new byte[2048];
        executable[0] = 'M';
        executable[1] = 'Z';
        assertError(upload(BUYER, "CS_IMAGE", executable), 422, 26001)
                .andExpect(jsonPath("$.data.allowed", contains("jpg", "png")))
                .andExpect(jsonPath("$.data.formats").value("jpg、png"))
                .andExpect(jsonPath("$.data.kind_name").value("图片"));
        assertError(upload(BUYER, "CS_IMAGE", new byte[0]), 422, 26001);
        // 内容是受支持的格式，但该用途不允许
        assertError(upload(BUYER, "CS_IMAGE", MediaSamples.webp(100, 100)), 422, 26001);
    }

    @Test
    @DisplayName("文件名不影响存储：含路径与换行的文件名不进入存储键和响应")
    void ignoresClientFilename() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "../../evil\r\nX-Injected: 1.html", "text/html", MediaSamples.png(50, 50));
        long id = fileId(
                mockMvc.perform(authenticated(multipart(path(BUYER)).file(file).param("purpose", "CS_IMAGE"), BUYER)));
        assertThat(mapper.selectById(id).getStorageKey()).matches("private/2026/12/[0-9a-f]{32}\\.png");
        download(BUYER, contentPath(BUYER, id))
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Content-Disposition", "inline"))
                .andExpect(header().doesNotExist("X-Injected"));
    }

    @Test
    @DisplayName("超出大小 → 26002；短边不足 → 26003；店铺标志非正方形或过小 → 26004；损坏 → 26008；尺寸超过解码上限 → 26009")
    void rejectsByRule() throws Exception {
        assertError(upload(BUYER, "CS_IMAGE", new byte[5 * 1024 * 1024 + 1]), 422, 26002)
                .andExpect(jsonPath("$.data.max_size").value("5MB"));
        assertError(upload(MERCHANT, "PRODUCT_IMAGE", MediaSamples.jpeg(1200, 799)), 422, 26003)
                .andExpect(jsonPath("$.data.min_px").value(800))
                .andExpect(jsonPath("$.data.width").value(1200))
                .andExpect(jsonPath("$.data.height").value(799));
        assertError(upload(MERCHANT, "SHOP_LOGO", MediaSamples.png(300, 299)), 422, 26004);
        assertError(upload(MERCHANT, "SHOP_LOGO", MediaSamples.png(199, 199)), 422, 26004);
        upload(MERCHANT, "SHOP_LOGO", MediaSamples.png(200, 200)).andExpect(status().isOk());
        assertError(upload(MERCHANT, "PRODUCT_IMAGE", MediaSamples.pngHeaderOnly(1000, 1000)), 422, 26008);
        assertError(upload(MERCHANT, "PRODUCT_IMAGE", MediaSamples.pngHeaderOnly(12_000, 9_000)), 422, 26009)
                .andExpect(jsonPath("$.message").value("图片尺寸过大，请将长边缩小到 8200 像素以内后重新上传"))
                .andExpect(jsonPath("$.data.suggested_side_px").value(8200));
    }

    @Test
    @DisplayName("api.md 1.14 买家一分钟内第 21 次上传 → 429 + 42901，其他账号不受影响；计数在 Redis 中，键带端与账号")
    void limitsUploadsPerAccount() throws Exception {
        for (int i = 0; i < 20; i++) {
            assertError(upload(BUYER, "CS_IMAGE", new byte[0]), 422, 26001);
        }
        assertError(upload(BUYER, "CS_IMAGE", MediaSamples.png(10, 10)), 429, 42901);
        upload(OTHER_BUYER, "CS_IMAGE", MediaSamples.png(10, 10)).andExpect(status().isOk());
        assertThat(redis.keys("ink:test:rl:upload:*"))
                .containsExactlyInAnyOrder("ink:test:rl:upload:buyer:910001", "ink:test:rl:upload:buyer:910002");
    }

    @Test
    @DisplayName("NFR-007 私有文件：上传者本人可下载，响应头防嗅探且仅私有缓存")
    void uploaderDownloads() throws Exception {
        long id = fileId(upload(BUYER, "AFTERSALE_EVIDENCE", MediaSamples.png(60, 40)));
        byte[] image = Files.readAllBytes(stored(mapper.selectById(id)));
        download(BUYER, contentPath(BUYER, id))
                .andExpect(status().isOk())
                .andExpect(content().bytes(image))
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Cache-Control", "max-age=3600, private"))
                .andExpect(header().string("Content-Disposition", "inline"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    @DisplayName("NFR-007 他人凭签给自己的地址可下载；签名过期、换账号、换端或没有签名 → 26404")
    void signedDownload() throws Exception {
        long id = fileId(upload(BUYER, "AFTERSALE_EVIDENCE", MediaSamples.png(60, 40)));
        byte[] image = Files.readAllBytes(stored(mapper.selectById(id)));
        String url = fileRefService.findAll(List.of(id), MERCHANT).get(id).url();
        assertThat(url).startsWith("/api/v1/merchant/files/" + id + "/content?exp=");
        String query = url.substring(url.indexOf('?'));

        download(MERCHANT, url).andExpect(status().isOk()).andExpect(content().bytes(image));
        // 运营与商家的账号 ID 相同，端不同
        assertError(download(OPS, contentPath(OPS, id) + query), 404, 26404);
        assertError(download(OTHER_BUYER, contentPath(OTHER_BUYER, id) + query), 404, 26404);
        assertError(download(MERCHANT, contentPath(MERCHANT, id)), 404, 26404);

        CLOCK.advance(Duration.ofHours(2));
        assertError(download(MERCHANT, url), 404, 26404);
    }

    @Test
    @DisplayName("REQ-024 客服图片只有上传者能经 API-394 下载，持有效签名也不行")
    void csImageIsUploaderOnly() throws Exception {
        long id = fileId(upload(BUYER, "CS_IMAGE", MediaSamples.png(60, 40)));
        download(BUYER, contentPath(BUYER, id)).andExpect(status().isOk());
        String url = fileRefService.findAll(List.of(id), MERCHANT).get(id).url();
        assertError(download(MERCHANT, url), 404, 26404);
    }

    @Test
    @DisplayName("公开文件、不存在的文件、没有缩略图的规格、磁盘上已丢失的文件 → 26404；规格取值非法 → 40001")
    void notFoundCases() throws Exception {
        long publicId = fileId(upload(MERCHANT, "DESCRIPTION_IMAGE", MediaSamples.png(60, 40)));
        assertError(download(MERCHANT, contentPath(MERCHANT, publicId)), 404, 26404);
        assertError(download(MERCHANT, contentPath(MERCHANT, 999_999_999)), 404, 26404);

        long privateId = fileId(upload(MERCHANT, "REFERENCE_IMAGE", MediaSamples.png(60, 40)));
        String path = contentPath(MERCHANT, privateId);
        jdbc.update("UPDATE sys_file SET thumb_key = NULL WHERE id = ?", privateId);
        assertError(download(MERCHANT, path + "?variant=THUMB_800"), 404, 26404);
        assertError(download(MERCHANT, path + "?variant=HUGE"), 400, 40001);
        Files.delete(stored(mapper.selectById(privateId)));
        assertError(download(MERCHANT, path), 404, 26404);
    }

    @Test
    @DisplayName("NFR-007 私有缩略图经 API-394 下载，格式为 JPEG；原图为 webp 时同样")
    void downloadsPrivateThumbnails() throws Exception {
        long id = fileId(upload(MERCHANT, "REFERENCE_IMAGE", MediaSamples.webp(1000, 500)));
        FileRef ref = fileRefService.findAll(List.of(id), MERCHANT).get(id);
        assertThat(ref.thumbUrl()).endsWith("&variant=THUMB_800");
        assertThat(ref.thumbSmallUrl()).endsWith("&variant=THUMB_400");

        Map<String, Integer> widths = Map.of(ref.thumbUrl(), 800, ref.thumbSmallUrl(), 400);
        for (Map.Entry<String, Integer> thumbnail : widths.entrySet()) {
            byte[] body = download(MERCHANT, thumbnail.getKey())
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", "image/jpeg"))
                    .andReturn()
                    .getResponse()
                    .getContentAsByteArray();
            assertThat(width(body)).isEqualTo(thumbnail.getValue());
        }
    }

    @Test
    @DisplayName("三端未登录 → 40101")
    void requiresLogin() throws Exception {
        for (String client : List.of("buyer", "merchant", "ops")) {
            String base = "/api/v1/" + client + "/files";
            assertError(
                    mockMvc.perform(
                            multipart(base).file(part(MediaSamples.png(10, 10))).param("purpose", "CS_IMAGE")),
                    401,
                    40101);
            assertError(mockMvc.perform(get(base + "/1/content")), 401, 40101);
        }
    }

    @Test
    @DisplayName("T-010 DoD 引用校验：他人文件、其他端同 ID 账号的文件、用途不符、不存在 → 26007，报告请求顺序中的第一个")
    void rejectsInvalidReferences() throws Exception {
        long own = fileId(upload(BUYER, "AFTERSALE_EVIDENCE", MediaSamples.png(10, 10)));
        long ownOtherPurpose = fileId(upload(BUYER, "CS_IMAGE", MediaSamples.png(10, 10)));
        long others = fileId(upload(OTHER_BUYER, "AFTERSALE_EVIDENCE", MediaSamples.png(10, 10)));

        assertReferenceInvalid(BUYER, List.of(own, others, ownOtherPurpose), others);
        assertReferenceInvalid(BUYER, List.of(own, ownOtherPurpose, others), ownOtherPurpose);
        assertReferenceInvalid(MERCHANT, List.of(own), own);
        assertReferenceInvalid(BUYER, List.of(999_999_999L), 999_999_999L);
        assertThat(mapper.selectById(own).getReferencedAt()).isNull();
    }

    @Test
    @DisplayName("引用成功后标记 referenced_at，且只置一次；须在业务事务内调用，事务回滚则标记撤销")
    void marksReferencedOnce() throws Exception {
        long id = fileId(upload(BUYER, "AFTERSALE_EVIDENCE", MediaSamples.png(10, 10)));
        assertThatThrownBy(() -> fileReferenceService.reference(BUYER, FilePurpose.AFTERSALE_EVIDENCE, List.of(id)))
                .isInstanceOf(IllegalTransactionStateException.class);

        transaction.executeWithoutResult(tx -> {
            fileReferenceService.reference(BUYER, FilePurpose.AFTERSALE_EVIDENCE, List.of(id));
            tx.setRollbackOnly();
        });
        assertThat(mapper.selectById(id).getReferencedAt()).isNull();

        reference(BUYER, List.of(id, id));
        CLOCK.advance(Duration.ofMinutes(5));
        reference(BUYER, List.of(id));
        reference(BUYER, List.of());
        assertThat(mapper.selectById(id).getReferencedAt()).isEqualTo(LocalDateTime.parse(NOW));
    }

    @Test
    @DisplayName("种子数据中的公开图片：地址与 demo-assets 的文件名一致")
    void seedFileRef() {
        StoredFile seed = mapper.selectOne(
                new LambdaQueryWrapper<StoredFile>().eq(StoredFile::getStorageKey, "public/demo/p101-1.jpg"));
        FileRef ref = fileRefService.findAll(List.of(seed.getId()), BUYER).get(seed.getId());
        assertThat(ref.url()).isEqualTo("/files/pub/demo/p101-1.jpg");
        assertThat(ref.thumbUrl()).isEqualTo("/files/pub/demo/thumb/p101-1_800.jpg");
        assertThat(ref.thumbSmallUrl()).isEqualTo("/files/pub/demo/thumb/p101-1_400.jpg");
    }

    private void reference(CurrentUser user, List<Long> ids) {
        transaction.executeWithoutResult(
                tx -> fileReferenceService.reference(user, FilePurpose.AFTERSALE_EVIDENCE, ids));
    }

    private void assertReferenceInvalid(CurrentUser user, List<Long> ids, long reported) {
        assertThatThrownBy(() -> reference(user, ids)).isInstanceOfSatisfying(BizException.class, e -> {
            assertThat(e.getErrorCode()).isEqualTo(ErrorCode.FILE_REFERENCE_INVALID);
            assertThat(e.getData()).isEqualTo(Map.of("file_id", reported));
        });
    }

    private ResultActions upload(CurrentUser user, String purpose, byte[] content) throws Exception {
        return mockMvc.perform(
                authenticated(multipart(path(user)).file(part(content)).param("purpose", purpose), user));
    }

    private ResultActions download(CurrentUser user, String url) throws Exception {
        return mockMvc.perform(authenticated(get(url), user));
    }

    private void assertNoRecord(CurrentUser user) {
        assertThat(mapper.selectCount(
                        new LambdaQueryWrapper<StoredFile>().eq(StoredFile::getUploaderId, user.accountId())))
                .isZero();
    }

    /** 公开文件读存储中的文件（下载由 Nginx 直出），私有文件经 API-394。 */
    private byte[] downloadVariant(CurrentUser user, long id, FileVariant variant) throws Exception {
        StoredFile file = mapper.selectById(id);
        if (file.getVisibility() == FileVisibility.PUBLIC) {
            return Files.readAllBytes(FILE_ROOT.resolve(file.keyOf(variant)));
        }
        return download(user, contentPath(user, id) + "?variant=" + variant.name())
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
    }

    /** 文件名与 Content-Type 固定写成 jpg：服务端不应使用它们。 */
    private static MockMultipartFile part(byte[] content) {
        return new MockMultipartFile("file", "photo.jpg", "image/jpeg", content);
    }

    /** 以该账号的真实会话发起请求：三端各用本端会话 Cookie，经各端会话拦截器认证（T-012 起商家 / 运营端同样接入）。 */
    private <B extends AbstractMockHttpServletRequestBuilder<B>> B authenticated(B request, CurrentUser user) {
        boolean isBuyer = user.accountType() == OperatorType.BUYER;
        String token = sessionService
                .open(
                        user.accountType(),
                        user.accountId(),
                        isBuyer ? LoginMethod.SMS : LoginMethod.PASSWORD,
                        false,
                        Duration.ofHours(24),
                        isBuyer ? null : Duration.ofHours(2))
                .token();
        String cookie = switch (user.accountType()) {
            case BUYER -> "INK_B_SID";
            case MERCHANT -> "INK_M_SID";
            case OPS -> "INK_O_SID";
            case SYSTEM -> throw new IllegalArgumentException("SYSTEM has no session");
        };
        return request.cookie(new Cookie(cookie, token));
    }

    private static String path(CurrentUser user) {
        return "/api/v1/" + user.accountType().name().toLowerCase(Locale.ROOT) + "/files";
    }

    private static String contentPath(CurrentUser user, long fileId) {
        return path(user) + "/" + fileId + "/content";
    }

    private long fileId(ResultActions uploaded) throws Exception {
        String body =
                uploaded.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return jsonMapper.readTree(body).path("data").path("file_id").asLong();
    }

    private static int width(byte[] image) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(image)).getWidth();
    }

    private static Path stored(StoredFile file) {
        return FILE_ROOT.resolve(file.getStorageKey());
    }

    private static ResultActions assertError(ResultActions result, int httpStatus, int code) throws Exception {
        return result.andExpect(status().is(httpStatus))
                .andExpect(jsonPath("$.code").value(code));
    }
}
