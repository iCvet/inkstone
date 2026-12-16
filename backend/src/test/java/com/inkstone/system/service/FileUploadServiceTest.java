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

import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.common.redis.LocalRateLimiter;
import com.inkstone.common.redis.RedisKeys;
import com.inkstone.common.security.CurrentUser;
import com.inkstone.integration.ExternalServiceException;
import com.inkstone.integration.storage.StoragePort;
import com.inkstone.support.MediaSamples;
import com.inkstone.support.MutableClock;
import com.inkstone.system.domain.StoredFile;
import com.inkstone.system.mapper.StoredFileMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

/** API-393 的校验顺序与失败清理；完整链路见 {@code FileApiIT}。 */
class FileUploadServiceTest {

    private static final CurrentUser MERCHANT = new CurrentUser(OperatorType.MERCHANT, 7, "digest");

    private final StoragePort storage = mock(StoragePort.class);
    private final StoredFileMapper mapper = mock(StoredFileMapper.class);
    private final MutableClock clock = MutableClock.at("2026-12-16T10:00:00");
    private final FileUploadService service = new FileUploadService(
            new ImageProcessor(),
            new Mp4Inspector(),
            storage,
            mapper,
            new FileRefService(mapper, storage, new FileUrlSigner("", clock)),
            // Redis 不可用时的降级实现
            new LocalRateLimiter(1),
            new RedisKeys("test"),
            clock);

    private Set<Path> tempFilesBefore;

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
