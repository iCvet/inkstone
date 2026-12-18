package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.redis.LocalRateLimiter;
import com.inkstone.common.redis.RedisKeys;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.integration.ExternalServiceException;
import com.inkstone.integration.storage.StoragePort;
import com.inkstone.support.MediaSamples;
import com.inkstone.support.Mp4Builder;
import com.inkstone.support.Mp4Parts;
import com.inkstone.support.MutableClock;
import com.inkstone.support.Poll;
import com.inkstone.system.domain.StoredFile;
import com.inkstone.system.mapper.StoredFileMapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

/** API-393 的校验顺序与失败清理；完整链路见 {@code FileApiIT}。 */
class FileUploadServiceTest {

    private static final CurrentUser MERCHANT = new CurrentUser(OperatorType.MERCHANT, 7, "digest");

    private final StoragePort storage = mock(StoragePort.class);
    private final StoredFileMapper mapper = mock(StoredFileMapper.class);
    private final MutableClock clock = MutableClock.at("2026-12-16T10:00:00");
    private final UploadQueue queue = new UploadQueue();
    private final FileUploadService service = service(new MediaProcess());

    private Set<Path> tempFilesBefore;

    private FileUploadService service(MediaProcess mediaProcess) {
        return new FileUploadService(
                queue,
                mediaProcess,
                storage,
                mapper,
                new FileRefService(mapper, storage, new FileUrlSigner("", clock)),
                // Redis 不可用时的降级实现
                new LocalRateLimiter(1),
                new RedisKeys("test"),
                clock);
    }

    @BeforeEach
    void setUp() throws IOException {
        tempFilesBefore = tempFiles();
    }

    @Test
    @DisplayName("写存储失败 → 26501，不插入记录、不留临时文件")
    void storageFailure() throws IOException {
        doThrow(new ExternalServiceException("disk full")).when(storage).put(anyString(), any());

        assertThat(uploadError("REFERENCE_IMAGE", MediaSamples.png(10, 10)).getErrorCode())
                .isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        verify(mapper, never()).insert(any(StoredFile.class));
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
    }

    @ParameterizedTest
    @ValueSource(strings = {"_800.jpg", "_400.jpg"})
    @DisplayName("写缩略图失败 → 26501，已写入的原图与缩略图全部删除")
    void thumbnailStorageFailure(String failingSuffix) throws IOException {
        List<String> stored = fakeStorage(failingSuffix);

        assertThat(uploadError("REFERENCE_IMAGE", MediaSamples.png(10, 10)).getErrorCode())
                .isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        verify(storage, atLeast(2)).put(anyString(), any());
        assertThat(stored).isEmpty();
        verify(mapper, never()).insert(any(StoredFile.class));
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
    }

    @Test
    @DisplayName("插入记录失败时删除原图与两张缩略图，不留临时文件，原异常继续抛出")
    void insertFailure() throws IOException {
        List<String> stored = fakeStorage("none");
        DataAccessResourceFailureException failure = new DataAccessResourceFailureException("db down");
        when(mapper.insert(any(StoredFile.class))).thenThrow(failure);

        assertThatThrownBy(() -> service.upload(MERCHANT, "REFERENCE_IMAGE", file(MediaSamples.png(10, 10))))
                .isSameAs(failure);
        verify(storage, times(3)).put(anyString(), any());
        assertThat(stored).isEmpty();
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
    }

    @Test
    @DisplayName("校验不通过时不写存储、不留临时文件")
    void rejectedUploadLeavesNothing() throws IOException {
        assertThat(uploadError("PRODUCT_IMAGE", MediaSamples.png(799, 900)).getErrorCode())
                .isEqualTo(ErrorCode.FILE_IMAGE_TOO_SMALL);
        verify(storage, never()).put(anyString(), any());
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
    }

    @Test
    @DisplayName("REQ-008 大小上限含边界：10MB 放行到格式校验，多 1 字节 → 26002；先于格式校验")
    void sizeBoundary() {
        int limit = 10 * 1024 * 1024;
        assertThat(uploadError("PRODUCT_IMAGE", new byte[limit]).getErrorCode())
                .isEqualTo(ErrorCode.FILE_FORMAT_UNSUPPORTED);

        BizException tooLarge = uploadError("PRODUCT_IMAGE", new byte[limit + 1]);
        assertThat(tooLarge.getErrorCode()).isEqualTo(ErrorCode.FILE_SIZE_EXCEEDED);
        assertThat(tooLarge.getData()).isEqualTo(Map.of("max_size", "10MB", "max_mb", 10, "kind_name", "图片"));
    }

    @ParameterizedTest
    @CsvSource({"BUYER,CS_IMAGE,20", "MERCHANT,REFERENCE_IMAGE,60", "OPS,KNOWLEDGE_IMAGE,60"})
    @DisplayName("api.md 1.14 每账号每分钟上传次数：失败的也计，超过 → 42901，先于大小校验；用途不符的不计；换账号、换端不受影响")
    void limitsUploadsPerAccount(OperatorType client, String purpose, int limit) {
        CurrentUser user = new CurrentUser(client, 7, "digest");
        byte[] unsupported = new byte[0];
        byte[] oversized = new byte[10 * 1024 * 1024 + 1];
        assertThat(uploadError(user, "NO_SUCH_PURPOSE", unsupported)).isEqualTo(ErrorCode.FILE_PURPOSE_UNSUPPORTED);
        for (int i = 0; i < limit; i++) {
            assertThat(uploadError(user, purpose, unsupported)).isEqualTo(ErrorCode.FILE_FORMAT_UNSUPPORTED);
        }
        assertThat(uploadError(user, purpose, oversized)).isEqualTo(ErrorCode.TOO_MANY_REQUESTS);
        assertThat(uploadError(user, "NO_SUCH_PURPOSE", unsupported)).isEqualTo(ErrorCode.FILE_PURPOSE_UNSUPPORTED);

        assertThat(uploadError(new CurrentUser(client, 8, "digest"), purpose, unsupported))
                .isEqualTo(ErrorCode.FILE_FORMAT_UNSUPPORTED);
        OperatorType otherClient = client == OperatorType.MERCHANT ? OperatorType.OPS : OperatorType.MERCHANT;
        String otherPurpose = client == OperatorType.MERCHANT ? "KNOWLEDGE_IMAGE" : "REFERENCE_IMAGE";
        assertThat(uploadError(new CurrentUser(otherClient, 7, "digest"), otherPurpose, unsupported))
                .isEqualTo(ErrorCode.FILE_FORMAT_UNSUPPORTED);
    }

    @Test
    @DisplayName("处理超时、异常退出、结果伪造：不写存储，子进程留下的文件一并清理，日志含端、账号、用途、格式与大小")
    void processFailureLeavesNothing() throws IOException {
        Logger logger = (Logger) LoggerFactory.getLogger(MediaProcess.class);
        ListAppender<ILoggingEvent> logs = new ListAppender<>();
        logs.start();
        logger.addAppender(logs);
        FileUploadService stubbed = service(stubProcess(Duration.ofSeconds(3)));
        try {
            byte[] hanging = WorkerStub.content("litter", "hang");
            assertThat(uploadError(stubbed, hanging)).isEqualTo(ErrorCode.FILE_CORRUPTED);
            assertThat(logs.list.getLast().getLevel()).isEqualTo(Level.WARN);
            assertThat(logs.list.getLast().getFormattedMessage())
                    .contains("MERCHANT 7, purpose=REFERENCE_IMAGE, type=PNG, bytes=" + hanging.length);
        } finally {
            logger.detachAppender(logs);
        }
        assertThat(uploadError(stubbed, WorkerStub.content("litter", "halt 5")))
                .isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        assertThat(uploadError(stubbed, WorkerStub.content("litter", "result OK 99999999 1 0 0")))
                .isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);

        verify(storage, never()).put(anyString(), any());
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
        assertThat(queue.isIdle()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "sanitizing\nhang",
                "thumbnails\nsanitized\nhang",
                "thumbnails\nsanitized\nresult OK 8 8 0 0\nhang"
            })
    @DisplayName("NFR-021 改写到一半、已改名、已写结果后挂起，到时限都是 26008，不写存储，不留临时文件")
    void timeoutDuringSanitizingLeavesNothing(String commands) throws IOException {
        FileUploadService stubbed = service(stubProcess(Duration.ofSeconds(3)));
        assertThat(uploadError(stubbed, WorkerStub.content(commands))).isEqualTo(ErrorCode.FILE_CORRUPTED);
        verify(storage, never()).put(anyString(), any());
        verify(mapper, never()).insert(any(StoredFile.class));
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
    }

    @Test
    @DisplayName("REQ-008-AC12 ⑥ 结构损坏的 mp4 → 26008，不写存储、不插入记录、不留临时文件")
    void rejectsCorruptedVideo() throws IOException {
        byte[] video = Mp4Builder.v3().build();
        assertThat(uploadError("PRODUCT_VIDEO", Arrays.copyOf(video, video.length - 10))
                        .getErrorCode())
                .isEqualTo(ErrorCode.FILE_CORRUPTED);
        verify(storage, never()).put(anyString(), any());
        verify(mapper, never()).insert(any(StoredFile.class));
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
    }

    @Test
    @DisplayName("REQ-008-AC12 视频保存的是原地改写后的文件：长度与上传相同、只剩白名单，大小与 SHA-256 取自它；不留临时文件")
    void storesSanitizedVideo() throws Exception {
        Map<String, byte[]> stored = new HashMap<>();
        doAnswer(call -> stored.put(
                        call.getArgument(0), call.<InputStream>getArgument(1).readAllBytes()))
                .when(storage)
                .put(anyString(), any());
        when(mapper.insert(any(StoredFile.class))).thenAnswer(call -> {
            call.<StoredFile>getArgument(0).setId(1L);
            return 1;
        });
        byte[] upload = Mp4Builder.v3().build();
        service.upload(MERCHANT, "PRODUCT_VIDEO", file(upload));

        ArgumentCaptor<StoredFile> inserted = ArgumentCaptor.captor();
        verify(mapper).insert(inserted.capture());
        StoredFile file = inserted.getValue();
        byte[] saved = stored.get(file.getStorageKey());
        assertThat(stored).hasSize(1);
        assertThat(saved).hasSameSizeAs(upload).isNotEqualTo(upload);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, upload);
        assertThat(file.getSizeBytes()).isEqualTo(upload.length);
        assertThat(file.getSha256())
                .isEqualTo(HexFormat.of()
                        .formatHex(MessageDigest.getInstance("SHA-256").digest(saved)));
        assertThat(file.getDurationSec()).isEqualTo(3);
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
    }

    @Test
    @DisplayName("NFR-021 没有改写后的文件 → 26501，不退回保存上传的原始文件")
    void neverStoresOriginal() throws IOException {
        FileUploadService stubbed = service(stubProcess(Duration.ofSeconds(30)));
        assertThat(uploadError(stubbed, WorkerStub.content("thumbnails", "result OK 8 8 0 0")))
                .isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        verify(storage, never()).put(anyString(), any());
        verify(mapper, never()).insert(any(StoredFile.class));
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
    }

    @Test
    @DisplayName("NFR-021 保存的是改写后的文件，大小与 SHA-256 取自它而不是上传的内容")
    void storesSanitizedFile() throws Exception {
        Map<String, byte[]> stored = new HashMap<>();
        doAnswer(call -> stored.put(
                        call.getArgument(0), call.<InputStream>getArgument(1).readAllBytes()))
                .when(storage)
                .put(anyString(), any());
        when(mapper.insert(any(StoredFile.class))).thenAnswer(call -> {
            call.<StoredFile>getArgument(0).setId(1L);
            return 1;
        });
        byte[] upload = WorkerStub.content("thumbnails", "sanitized", "result OK 8 8 0 0");
        service(stubProcess(Duration.ofSeconds(30))).upload(MERCHANT, "REFERENCE_IMAGE", file(upload));

        ArgumentCaptor<StoredFile> inserted = ArgumentCaptor.captor();
        verify(mapper).insert(inserted.capture());
        StoredFile file = inserted.getValue();
        assertThat(stored).hasSize(3);
        assertThat(stored.get(file.getStorageKey()))
                .isEqualTo(WorkerStub.SANITIZED)
                .isNotEqualTo(upload);
        assertThat(file.getSizeBytes()).isEqualTo(WorkerStub.SANITIZED.length);
        byte[] sha256 = MessageDigest.getInstance("SHA-256").digest(WorkerStub.SANITIZED);
        assertThat(file.getSha256()).isEqualTo(HexFormat.of().formatHex(sha256));
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
    }

    @Test
    @DisplayName("请求线程在处理中被中断 → 26501，子进程结束、临时文件清理，中断标志保留")
    void interruptionCleansUp() throws Exception {
        FileUploadService stubbed = service(stubProcess(Duration.ofSeconds(30)));
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CompletableFuture<Thread> request = new CompletableFuture<>();
            Future<Boolean> isInterrupted = executor.submit(() -> {
                request.complete(Thread.currentThread());
                assertThat(uploadError(stubbed, WorkerStub.content("litter", "hang")))
                        .isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
                return Thread.currentThread().isInterrupted();
            });
            Poll.until(
                    Duration.ofSeconds(10),
                    "child process",
                    () -> ProcessHandle.current().children().findAny().isPresent());

            request.join().interrupt();
            assertThat(isInterrupted.get()).isTrue();
        }
        assertThat(ProcessHandle.current().children()).isEmpty();
        assertThat(tempFiles()).isEqualTo(tempFilesBefore);
        assertThat(queue.isIdle()).isTrue();
    }

    @Test
    @DisplayName("停止应用：处理中与排队中的上传都以 26501 结束；停止完成时没有子进程和临时文件")
    void shutdownCleansUp() throws Exception {
        FileUploadService stubbed = service(stubProcess(Duration.ofSeconds(30)));
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<ErrorCode>> uploads = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                uploads.add(executor.submit(() -> uploadError(stubbed, WorkerStub.content("hang"))));
            }
            Poll.until(
                    Duration.ofSeconds(10),
                    "one processing, two waiting",
                    () -> queue.waitingCount() == 2
                            && ProcessHandle.current().children().findAny().isPresent());

            stubbed.shutdown();
            assertThat(queue.isIdle()).isTrue();
            assertThat(ProcessHandle.current().children()).isEmpty();
            assertThat(tempFiles()).isEqualTo(tempFilesBefore);
            for (Future<ErrorCode> upload : uploads) {
                assertThat(upload.get()).isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
            }
        }
    }

    @Test
    @DisplayName("同一账号已有 3 个上传未完成时，第 4 个 → 42901，先于大小校验；其他账号不受影响")
    void limitsConcurrentUploadsPerAccount() {
        byte[] oversized = new byte[10 * 1024 * 1024 + 1];
        List<UploadQueue.Place> places = List.of(queue.enter(MERCHANT), queue.enter(MERCHANT), queue.enter(MERCHANT));
        assertThat(uploadError(MERCHANT, "REFERENCE_IMAGE", oversized)).isEqualTo(ErrorCode.TOO_MANY_REQUESTS);
        assertThat(uploadError(new CurrentUser(OperatorType.MERCHANT, 8, "digest"), "REFERENCE_IMAGE", oversized))
                .isEqualTo(ErrorCode.FILE_SIZE_EXCEEDED);
        places.getFirst().close();
        assertThat(uploadError(MERCHANT, "REFERENCE_IMAGE", oversized)).isEqualTo(ErrorCode.FILE_SIZE_EXCEEDED);
    }

    private static MediaProcess stubProcess(Duration timeout) {
        return new MediaProcess(
                Path.of(System.getProperty("java.home"), "bin", "java"), WorkerStub.class.getName(), timeout);
    }

    private static ErrorCode uploadError(FileUploadService target, byte[] content) {
        return assertThatExceptionOfType(BizException.class)
                .isThrownBy(() -> target.upload(MERCHANT, "REFERENCE_IMAGE", file(content)))
                .actual()
                .getErrorCode();
    }

    /** 记录存储中现有的键；以 {@code failingSuffix} 结尾的键写入失败。 */
    private List<String> fakeStorage(String failingSuffix) {
        List<String> stored = new ArrayList<>();
        doAnswer(call -> {
                    String key = call.getArgument(0);
                    if (key.endsWith(failingSuffix)) {
                        throw new ExternalServiceException("disk full");
                    }
                    return stored.add(key);
                })
                .when(storage)
                .put(anyString(), any());
        doAnswer(call -> stored.remove(call.<String>getArgument(0)))
                .when(storage)
                .delete(anyString());
        return stored;
    }

    private ErrorCode uploadError(CurrentUser user, String purpose, byte[] content) {
        return assertThatExceptionOfType(BizException.class)
                .isThrownBy(() -> service.upload(user, purpose, file(content)))
                .actual()
                .getErrorCode();
    }

    private BizException uploadError(String purpose, byte[] content) {
        return assertThatExceptionOfType(BizException.class)
                .isThrownBy(() -> service.upload(MERCHANT, purpose, file(content)))
                .actual();
    }

    private static MultipartFile file(byte[] content) {
        return new MockMultipartFile("file", "a.png", "image/png", content);
    }

    private static Set<Path> tempFiles() throws IOException {
        try (Stream<Path> files = Files.list(Path.of(System.getProperty("java.io.tmpdir")))) {
            return files.filter(path -> path.getFileName().toString().startsWith("inkstone-upload-"))
                    .collect(Collectors.toSet());
        }
    }
}
