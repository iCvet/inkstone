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
import java.util.HexFormat;
import java.util.Map;
import java.util.Random;
import java.util.stream.Stream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/** 图片与视频内容的读取（API-393「解码读取宽高 / 时长」，26008）。 */
class MediaInspectorTest {

    private final ImageProcessor images = new ImageProcessor();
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
    @DisplayName("内容截断或被改写：要么读出结果，要么 26008 / 26009，不抛出其他异常")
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
                assertThat(e.getErrorCode()).isIn(ErrorCode.FILE_CORRUPTED, ErrorCode.FILE_IMAGE_TOO_LARGE);
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("samples")
    @DisplayName("只有文件头、没有内容 → 26008")
    void headOnlyIsCorrupted(FileType type, byte[] content) {
        assertCorrupted(() -> inspect(type, Arrays.copyOf(content, FileType.HEAD_LENGTH)));
    }

    @ParameterizedTest(name = "{0} {2}x{3}")
    @MethodSource("oversizedImages")
    @DisplayName("解压炸弹：声明的像素数或边长超限，解码之前即 26009，并给出可用的长边")
    void rejectsOversizedImages(FileType type, byte[] content, int width, int height, int suggestedSide) {
        assertThatExceptionOfType(BizException.class)
                .isThrownBy(() -> inspect(type, content))
                .satisfies(e -> {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.FILE_IMAGE_TOO_LARGE);
                    assertThat(e.getData())
                            .isEqualTo(Map.of("suggested_side_px", suggestedSide, "width", width, "height", height));
                });
    }

    static Stream<Arguments> oversizedImages() {
        return Stream.of(
                Arguments.of(FileType.PNG, MediaSamples.pngHeaderOnly(60_000, 60_000), 60_000, 60_000, 7100),
                Arguments.of(FileType.PNG, MediaSamples.pngHeaderOnly(20_001, 1), 20_001, 1, 20_000),
                Arguments.of(FileType.PNG, MediaSamples.pngHeaderOnly(8_500, 6_001), 8_500, 6_001, 8400),
                Arguments.of(FileType.PNG, MediaSamples.pngHeaderOnly(12_000, 9_000), 12_000, 9_000, 8200),
                Arguments.of(FileType.PNG, MediaSamples.pngHeaderOnly(3_000, 20_000), 3_000, 20_000, 18_400),
                Arguments.of(FileType.PNG, MediaSamples.pngHeaderOnly(800, 25_000), 800, 25_000, 20_000),
                // 几十字节的 webp，内容合法，解开为 2.6 亿像素
                Arguments.of(FileType.WEBP, MediaSamples.webp(16_384, 16_384), 16_384, 16_384, 4000),
                Arguments.of(FileType.WEBP, MediaSamples.webp(16_000, 1_001), 16_000, 1_001, 15_900));
    }

    @Test
    @DisplayName("四通道（CMYK）JPEG → 26008")
    void rejectsCmykJpeg() {
        assertCorrupted(() -> inspect(FileType.JPEG, MediaSamples.cmykJpeg(64, 64)));
    }

    @Test
    @DisplayName("webp 小画布夹带超大内层帧 → 26008（解码器按内层帧尺寸分配内存）")
    void rejectsWebpWithOversizedInnerFrame() {
        assertCorrupted(() -> inspect(FileType.WEBP, MediaSamples.webpWithInnerFrame(16, 16, 16_383, 16_383)));
    }

    @Test
    @Timeout(5)
    @DisplayName("webp 数据提前结束 → 立即 26008（解码器自身会对余下的每个像素重试读取，36 字节占用解码名额数十秒）")
    void rejectsStarvedWebpQuickly() {
        // 声明 8824 × 79，数据只有 16 字节
        byte[] content =
                HexFormat.of().parseHex("524946461c000000574542505650384c100097002f77a2130088888f0000000000000000");
        assertCorrupted(() -> inspect(FileType.WEBP, content));
    }

    @Test
    @DisplayName("动图 webp → 26008")
    void rejectsAnimatedWebp() {
        assertCorrupted(() -> inspect(FileType.WEBP, MediaSamples.animatedWebp()));
    }

    @Test
    @DisplayName("大图按取样解码：手机 5000 万像素照片（8192 × 6144）可以通过")
    void acceptsLargePhoto() throws IOException {
        assertThat(inspect(FileType.JPEG, MediaSamples.jpeg(8192, 6144))).isEqualTo(new MediaInfo(8192, 6144, null));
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

    @ParameterizedTest(name = "{0} {1} {2} {3} → {4}x{5}")
    @CsvSource({"1,0,0,1,640,360", "0,1,-1,0,360,640", "-1,0,0,-1,640,360", "0,-1,1,0,360,640"})
    @DisplayName("视频宽高取显示方向：90° / 270° 旋转时互换，矩阵带平移量也能识别")
    void appliesVideoRotation(int a, int b, int c, int d, int width, int height) throws IOException {
        byte[] content = MediaSamples.mp4(640, 360, 10_000);
        // tkhd：盒类型 4 + 矩阵之前的 40 字节；矩阵依次为 a b u c d v x y w，16.16 定点
        ByteBuffer.wrap(content)
                .position(indexOf(content, "tkhd") + 4 + 40)
                .putInt(a << 16)
                .putInt(b << 16)
                .putInt(0)
                .putInt(c << 16)
                .putInt(d << 16)
                .putInt(0)
                .putInt(360 << 16)
                .putInt(0)
                .putInt(1 << 30);

        assertThat(inspect(FileType.MP4, content)).isEqualTo(new MediaInfo(width, height, 10));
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
        return type == FileType.MP4
                ? videos.inspect(file)
                : images.process(file, type).media();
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
