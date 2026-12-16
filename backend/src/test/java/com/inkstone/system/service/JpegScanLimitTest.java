package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.support.MediaSamples;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaInfo;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** JPEG 扫描段上限（api/system.md 4.4「解码资源」第 1 条）。 */
class JpegScanLimitTest {

    private static final int MAX_BYTES = 10 * 1024 * 1024;

    private final ImageProcessor processor = new ImageProcessor();

    @TempDir
    Path dir;

    @Test
    @DisplayName("普通与渐进式 JPEG 通过；32 段通过，33 段 → 26008")
    void limitsScans() throws IOException {
        byte[] progressive = MediaSamples.progressiveJpeg(900, 700);
        assertThat(scans(MediaSamples.jpeg(900, 700))).isEqualTo(1);
        assertThat(scans(progressive)).isEqualTo(10);
        assertAccepted(progressive);

        byte[] atLimit = MediaSamples.withExtraScans(progressive, 22);
        assertThat(scans(atLimit)).isEqualTo(32);
        assertAccepted(atLimit);

        assertCorrupted(MediaSamples.withExtraScans(progressive, 23));
        // 不区分是否渐进式
        assertCorrupted(MediaSamples.withExtraScans(MediaSamples.jpeg(900, 700), 32));
    }

    @Test
    @Timeout(5)
    @DisplayName("10MB、约 100 万个扫描段的文件很快被拒绝")
    void rejectsManyScansQuickly() throws IOException {
        byte[] jpeg = MediaSamples.progressiveJpeg(4000, 3000);
        assertCorrupted(MediaSamples.withExtraScans(jpeg, (MAX_BYTES - jpeg.length) / 10));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\0", "\u00FF", "\u00FF\0", "\u00FF\u00D0"})
    @Timeout(5)
    @DisplayName("图像数据之后全是填充、转义或重启标记，且没有 EOI：很快读完")
    void readsUnterminatedFilesQuickly(String unit) throws IOException {
        byte[] jpeg = MediaSamples.jpeg(100, 100);
        byte[] image = Arrays.copyOf(jpeg, jpeg.length - 2);
        assertThat(scans(MediaSamples.concat(image, repeated(unit, MAX_BYTES - image.length))))
                .isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\u00FF\u00E1\0\2", "\u00FF\u00E2\0\0", "\u00FF\u00FE\0\2"})
    @Timeout(5)
    @DisplayName("图像之前塞满空段的文件很快被拒绝（解码器保存 APP 段的耗时与段数的平方成正比）")
    void rejectsManySegmentsQuickly(String segment) throws IOException {
        byte[] jpeg = MediaSamples.jpeg(100, 100);
        byte[] image = Arrays.copyOfRange(jpeg, 2, jpeg.length);
        assertCorrupted(MediaSamples.concat(Arrays.copyOf(jpeg, 2), repeated(segment, MAX_BYTES - jpeg.length), image));
    }

    @Test
    @DisplayName("带 200 个 APP 段的正常图片可以通过")
    void acceptsManyMetadataSegments() throws IOException {
        byte[] jpeg = MediaSamples.jpeg(900, 700);
        for (int i = 0; i < 200; i++) {
            jpeg = MediaSamples.withApp1(jpeg, new byte[10]);
        }
        assertAccepted(jpeg);
    }

    static Stream<Arguments> hidingPrefixes() {
        return Stream.of(
                Arguments.of("长度为 0 的段", new byte[] {(byte) 0xFF, (byte) 0xFE, 0, 0}),
                Arguments.of("保留标记", new byte[] {(byte) 0xFF, 0x02, (byte) 0xFF, (byte) 0xFF}),
                Arguments.of("填充字节", new byte[] {(byte) 0xFF, (byte) 0xFF, 0, 1, 2}));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("hidingPrefixes")
    @DisplayName("扫描段不能藏在解码器不会跳过的内容之后")
    void countsScansBehindMalformedSegments(String name, byte[] prefix) throws IOException {
        byte[] jpeg = MediaSamples.progressiveJpeg(100, 100);
        byte[] more = MediaSamples.withExtraScans(new byte[2], 40);
        assertThat(scans(MediaSamples.concat(Arrays.copyOf(jpeg, jpeg.length - 2), prefix, more)))
                .isEqualTo(50);
    }

    @Test
    @DisplayName("开头是没有图像的空流、其后才是图片 → 26008：解码器会跳到后一幅图，绕过扫描段与通道数检查")
    void rejectsImageBehindTablesOnlyStream() throws IOException {
        byte[] tablesOnly = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xD9};
        assertCorrupted(MediaSamples.concat(tablesOnly, MediaSamples.jpeg(100, 100)));
        assertCorrupted(MediaSamples.concat(
                tablesOnly, MediaSamples.withExtraScans(MediaSamples.progressiveJpeg(100, 100), 40)));
    }

    private void assertAccepted(byte[] content) throws IOException {
        assertThat(processor.process(write(content), FileType.JPEG).media()).isEqualTo(new MediaInfo(900, 700, null));
    }

    private void assertCorrupted(byte[] content) throws IOException {
        Path file = write(content);
        assertThatExceptionOfType(BizException.class)
                .isThrownBy(() -> processor.process(file, FileType.JPEG))
                .extracting(BizException::getErrorCode)
                .isEqualTo(ErrorCode.FILE_CORRUPTED);
    }

    private int scans(byte[] content) throws IOException {
        return JpegHeader.read(write(content)).scans();
    }

    private static byte[] repeated(String unit, int length) {
        byte[] bytes = unit.getBytes(StandardCharsets.ISO_8859_1);
        byte[] result = new byte[length / bytes.length * bytes.length];
        for (int i = 0; i < result.length; i++) {
            result[i] = bytes[i % bytes.length];
        }
        return result;
    }

    private Path write(byte[] content) throws IOException {
        return Files.write(dir.resolve("sample.jpg"), content);
    }
}
