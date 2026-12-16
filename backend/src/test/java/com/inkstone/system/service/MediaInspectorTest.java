package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.support.MediaSamples;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaInfo;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import java.util.stream.Stream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** 图片与视频内容的读取（API-393「解码读取宽高 / 时长」，26008）。 */
class MediaInspectorTest {

    private final ImageInspector images = new ImageInspector();
    private final Mp4Inspector videos = new Mp4Inspector();

    @TempDir
    Path dir;

    static Stream<Arguments> samples() {
        return Stream.of(
                Arguments.of(FileType.JPEG, MediaSamples.jpeg(120, 80), new MediaInfo(120, 80, null)),
                Arguments.of(FileType.PNG, MediaSamples.png(120, 80), new MediaInfo(120, 80, null)),
                Arguments.of(FileType.WEBP, MediaSamples.webp(120, 80), new MediaInfo(120, 80, null)),
                Arguments.of(FileType.MP4, MediaSamples.mp4(640, 360, 61_000), new MediaInfo(640, 360, 61)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("samples")
    @DisplayName("REQ-008 从文件内容读出宽高与时长")
    void readsSizeAndDuration(FileType type, byte[] content, MediaInfo expected) throws IOException {
        assertThat(inspect(type, content)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("samples")
    @DisplayName("内容截断或被改写：要么读出结果，要么 26008，不抛出其他异常")
    void corruptedContentNeverEscapes(FileType type, byte[] content) throws IOException {
        Random random = new Random(20261216);
        for (int i = 0; i < 400; i++) {
            byte[] broken = Arrays.copyOf(content, i % 4 == 0 ? random.nextInt(content.length) : content.length);
            for (int flips = 0; flips < 3 && broken.length > 0; flips++) {
                broken[random.nextInt(broken.length)] = (byte) random.nextInt();
            }
            try {
                inspect(type, broken);
            } catch (BizException e) {
                assertThat(e.getErrorCode()).isEqualTo(ErrorCode.FILE_CORRUPTED);
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("samples")
    @DisplayName("只有文件头、没有内容 → 26008")
    void headOnlyIsCorrupted(FileType type, byte[] content) {
        assertCorrupted(() -> inspect(type, Arrays.copyOf(content, FileType.HEAD_LENGTH)));
    }

    @Test
    @DisplayName("解压炸弹：声明的像素数或边长超限，在解码之前拒绝")
    void rejectsDecompressionBombs() {
        assertCorrupted(() -> inspect(FileType.PNG, MediaSamples.pngHeaderOnly(60_000, 60_000)));
        assertCorrupted(() -> inspect(FileType.PNG, MediaSamples.pngHeaderOnly(ImageInspector.MAX_SIDE + 1, 1)));
        // 几十字节的 webp，内容合法，解开为 2.6 亿像素
        assertCorrupted(() -> inspect(FileType.WEBP, MediaSamples.webp(16_384, 16_384)));
        assertCorrupted(() -> inspect(FileType.WEBP, MediaSamples.webp(16_000, 1_001)));
    }

    @Test
    @DisplayName("webp 小画布夹带超大内层帧 → 26008（解码器按内层帧尺寸分配内存）")
    void rejectsWebpWithOversizedInnerFrame() {
        assertCorrupted(() -> inspect(FileType.WEBP, MediaSamples.webpWithInnerFrame(16, 16, 16_383, 16_383)));
    }

    @Test
    @DisplayName("动图 webp → 26008")
    void rejectsAnimatedWebp() {
        assertCorrupted(() -> inspect(FileType.WEBP, MediaSamples.animatedWebp()));
    }

    @Test
    @DisplayName("大图按取样解码：4800 万像素照片可以通过")
    void acceptsLargePhoto() throws IOException {
        assertThat(inspect(FileType.JPEG, MediaSamples.jpeg(8064, 6048))).isEqualTo(new MediaInfo(8064, 6048, null));
    }

    @Test
    @DisplayName("视频时长不足 1 秒的部分进位：180.000 秒为 180，180.001 秒为 181")
    void roundsVideoDurationUp() throws IOException {
        assertThat(inspect(FileType.MP4, MediaSamples.mp4(640, 360, 180_000)).durationSec())
                .isEqualTo(180);
        assertThat(inspect(FileType.MP4, MediaSamples.mp4(640, 360, 180_001)).durationSec())
                .isEqualTo(181);
    }

    @Test
    @DisplayName("总时长写得比视频轨短时，按视频轨计")
    void usesLongestDuration() throws IOException {
        byte[] content = MediaSamples.mp4(640, 360, 200_000);
        // mvhd：盒头 8 + 版本与标志 4 + 创建 / 修改时间 8 + 时间单位 4 之后是时长
        ByteBuffer.wrap(content).putInt(indexOf(content, "mvhd") + 4 + 16, 1_000);

        assertThat(inspect(FileType.MP4, content).durationSec()).isEqualTo(200);
    }

    @Test
    @DisplayName("没有视频轨、时长未知、盒长度超出文件或大到不合理 → 26008")
    void rejectsUnusableMp4() {
        assertCorrupted(() -> inspect(FileType.MP4, MediaSamples.mp4("isom", "soun", 0, 0, 60_000)));
        assertCorrupted(() -> inspect(FileType.MP4, MediaSamples.mp4(640, 360, 0)));

        byte[] oversized = MediaSamples.mp4(640, 360, 60_000);
        ByteBuffer.wrap(oversized).putInt(indexOf(oversized, "mvhd") - 4, Integer.MAX_VALUE);
        assertCorrupted(() -> inspect(FileType.MP4, oversized));

        byte[] hugeHeader = MediaSamples.concat(
                MediaSamples.box("ftyp", "isom0000".getBytes(StandardCharsets.US_ASCII)),
                MediaSamples.box("moov", MediaSamples.box("mvhd", new byte[70_000])));
        assertCorrupted(() -> inspect(FileType.MP4, hugeHeader));
    }

    @Test
    @DisplayName("大量空盒、深层嵌套的 mp4 很快被拒绝")
    void rejectsPathologicalMp4Structure() {
        byte[] empties = new byte[8 * 20_000];
        for (int i = 0; i < empties.length; i += 8) {
            System.arraycopy(MediaSamples.box("free", new byte[0]), 0, empties, i, 8);
        }
        assertCorrupted(() -> inspect(FileType.MP4, empties));

        byte[] nested = new byte[0];
        for (int i = 0; i < 5_000; i++) {
            nested = MediaSamples.box("moov", nested);
        }
        byte[] deep = nested;
        assertCorrupted(() -> inspect(FileType.MP4, deep));
    }

    private MediaInfo inspect(FileType type, byte[] content) throws IOException {
        Path file = Files.write(dir.resolve("sample"), content);
        return type == FileType.MP4 ? videos.inspect(file) : images.inspect(file, type);
    }

    private static void assertCorrupted(ThrowingCallable call) {
        assertThatExceptionOfType(BizException.class)
                .isThrownBy(call)
                .extracting(BizException::getErrorCode)
                .isEqualTo(ErrorCode.FILE_CORRUPTED);
    }

    private static int indexOf(byte[] content, String type) {
        return new String(content, StandardCharsets.ISO_8859_1).indexOf(type);
    }
}
