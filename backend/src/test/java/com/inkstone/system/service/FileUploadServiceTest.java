package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.inkstone.common.audit.OperatorType;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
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
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
            new ImageInspector(),
            new Mp4Inspector(),
            storage,
            mapper,
            new FileRefService(mapper, storage, new FileUrlSigner("", clock)),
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

    @Test
    @DisplayName("插入记录失败时删除已写入的文件，不留临时文件，原异常继续抛出")
    void insertFailure() throws IOException {
        DataAccessResourceFailureException failure = new DataAccessResourceFailureException("db down");
        when(mapper.insert(any(StoredFile.class))).thenThrow(failure);

        assertThatThrownBy(() -> service.upload(MERCHANT, "REFERENCE_IMAGE", file(MediaSamples.png(10, 10))))
                .isSameAs(failure);
        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(storage).put(key.capture(), any());
        verify(storage).delete(key.getValue());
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
