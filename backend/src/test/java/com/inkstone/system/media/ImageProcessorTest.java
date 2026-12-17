package com.inkstone.system.media;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.support.MediaSamples;
import com.inkstone.support.PrivacySamples;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaInfo;
import com.inkstone.system.media.ImageProcessor.ProcessedImage;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntBinaryOperator;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** 缩略图、EXIF 方向与取样步长（api/system.md 4.4）；内容校验见 {@link MediaInspectorTest}。 */
class ImageProcessorTest {

    @TempDir
    Path dir;

    @ParameterizedTest(name = "{0}x{1}")
    @CsvSource({"2000,1000,800,400,400,200", "600,300,600,300,400,200", "120,80,120,80,120,80", "5000,1,800,1,400,1"})
    @DisplayName("缩略图宽 800 / 400，按比例缩放，不放大")
    void scalesWithoutEnlarging(int width, int height, int largeWidth, int largeHeight, int smallWidth, int smallHeight)
            throws IOException {
        ProcessedImage image = process(FileType.PNG, MediaSamples.png(width, height));
        assertSize(image.largeThumbnail(), largeWidth, largeHeight);
        assertSize(image.smallThumbnail(), smallWidth, smallHeight);
        assertThat(FileType.detect(image.largeThumbnail())).contains(FileType.JPEG);
    }

    /** 四角依次为显示时的左上、右上、左下、右下；存储时为 红 绿 蓝 黄。 */
    @ParameterizedTest(name = "方向 {0}")
    @CsvSource({"1,R,G,B,Y", "2,G,R,Y,B", "3,Y,B,G,R", "4,B,Y,R,G", "5,R,B,G,Y", "6,B,R,Y,G", "7,Y,G,B,R", "8,G,Y,R,B"})
    @DisplayName("按 EXIF 方向输出缩略图，宽高取显示方向")
    void appliesExifOrientation(int orientation, char topLeft, char topRight, char bottomLeft, char bottomRight)
            throws IOException {
        byte[] jpeg = MediaSamples.encode(quadrants(1200, 600), "jpeg");
        for (ByteOrder order : new ByteOrder[] {ByteOrder.BIG_ENDIAN, ByteOrder.LITTLE_ENDIAN}) {
            byte[] content = MediaSamples.withExifOrientation(jpeg, orientation, order);
            ProcessedImage image = process(FileType.JPEG, content);

            boolean isTransposed = orientation >= 5;
            assertThat(image.media())
                    .isEqualTo(isTransposed ? new MediaInfo(600, 1200, null) : new MediaInfo(1200, 600, null));
            assertSize(image.largeThumbnail(), isTransposed ? 600 : 800, isTransposed ? 1200 : 400);
            assertSize(image.smallThumbnail(), 400, isTransposed ? 800 : 200);
            for (byte[] thumbnail : new byte[][] {image.largeThumbnail(), image.smallThumbnail()}) {
                BufferedImage shown = read(thumbnail);
                int right = shown.getWidth() - 10;
                int bottom = shown.getHeight() - 10;
                assertColor(shown, 10, 10, topLeft);
                assertColor(shown, right, 10, topRight);
                assertColor(shown, 10, bottom, bottomLeft);
                assertColor(shown, right, bottom, bottomRight);
                assertThat(new String(thumbnail, StandardCharsets.ISO_8859_1)).doesNotContain("Exif");
            }
        }
    }

    @Test
    @DisplayName("REQ-008-AC8 png 在图像数据之前带方向 6：宽高与缩略图为竖向；在图像数据之后的忽略")
    void appliesPngOrientation() throws IOException {
        byte[] png = MediaSamples.encode(quadrants(600, 400), "png");
        ProcessedImage image = process(FileType.PNG, PrivacySamples.png(png, PrivacySamples.pngExif(6)));
        assertThat(image.media()).isEqualTo(new MediaInfo(400, 600, null));
        for (byte[] thumbnail : new byte[][] {image.largeThumbnail(), image.smallThumbnail()}) {
            assertSize(thumbnail, 400, 600);
            BufferedImage shown = read(thumbnail);
            assertColor(shown, 10, 10, 'B');
            assertColor(shown, 390, 10, 'R');
            assertColor(shown, 10, 590, 'Y');
            assertColor(shown, 390, 590, 'G');
        }

        byte[] exifAfterImage = MediaSamples.concat(
                Arrays.copyOf(png, png.length - 12),
                PrivacySamples.pngExif(6),
                Arrays.copyOfRange(png, png.length - 12, png.length));
        assertThat(process(FileType.PNG, exifAfterImage).media()).isEqualTo(new MediaInfo(600, 400, null));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 9, -1})
    @DisplayName("方向取值非法时不旋转，不拒绝上传")
    void ignoresInvalidOrientation(int orientation) throws IOException {
        byte[] content =
                MediaSamples.withExifOrientation(MediaSamples.jpeg(120, 80), orientation, ByteOrder.BIG_ENDIAN);
        assertThat(process(FileType.JPEG, content).media()).isEqualTo(new MediaInfo(120, 80, null));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "Exif\0\0",
                "Exif\0\0MM\0*\0\0",
                "Exif\0\0MM\0*ÿÿÿÿ\0\1",
                "Exif\0\0MM\0*\0\0\0\bÿÿ\0\0",
                "http://ns.adobe.com/xap/1.0/\0"
            })
    @DisplayName("EXIF 结构损坏或 APP1 另有用途时按不旋转处理")
    void ignoresMalformedExif(String payload) throws IOException {
        byte[] content =
                MediaSamples.withApp1(MediaSamples.jpeg(120, 80), payload.getBytes(StandardCharsets.ISO_8859_1));
        assertThat(process(FileType.JPEG, content).media()).isEqualTo(new MediaInfo(120, 80, null));
    }

    @Test
    @DisplayName("透明部分铺白；不透明的灰度图亮度不变")
    void flattensTransparencyOntoWhite() throws IOException {
        BufferedImage transparent = new BufferedImage(1000, 1000, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = transparent.createGraphics();
        graphics.setColor(Color.RED);
        graphics.fillRect(0, 0, 500, 1000);
        graphics.dispose();
        BufferedImage shown = read(
                process(FileType.PNG, MediaSamples.encode(transparent, "png")).largeThumbnail());
        assertColor(shown, 100, 400, 'R');
        assertNear(shown, 700, 400, Color.WHITE);

        BufferedImage gray = new BufferedImage(1000, 1000, BufferedImage.TYPE_BYTE_GRAY);
        gray.getRaster().setSamples(0, 0, 1000, 1000, 0, filled(1_000_000, 100));
        for (String format : new String[] {"png", "jpeg"}) {
            byte[] content = MediaSamples.encode(gray, format);
            FileType type = format.equals("png") ? FileType.PNG : FileType.JPEG;
            assertNear(read(process(type, content).smallThumbnail()), 200, 200, new Color(100, 100, 100));
        }
    }

    @Test
    @DisplayName("REQ-008 长条描述图（750 × 10000）的缩略图保留全部细节，横向存储、按方向竖起的同样")
    void keepsDetailOfLongImages() throws IOException {
        // 2 像素宽的竖条纹：若隔列取样，条纹会消失或变形
        BufferedImage upright = striped(750, 10_000, (x, y) -> x);
        assertStripes(process(FileType.PNG, MediaSamples.encode(upright, "png")));

        BufferedImage lying = striped(10_000, 750, (x, y) -> y);
        assertStripes(process(
                FileType.JPEG,
                MediaSamples.withExifOrientation(MediaSamples.encode(lying, "jpeg"), 5, ByteOrder.BIG_ENDIAN)));
    }

    @Test
    @DisplayName("渐进式、扫描段与 APP 段很多的 JPEG，能解码的都按正常图片处理")
    void acceptsUnusualJpegs() throws IOException {
        byte[] progressive = MediaSamples.progressiveJpeg(120, 80);
        byte[] manySegments = MediaSamples.jpeg(120, 80);
        for (int i = 0; i < 1001; i++) {
            manySegments = MediaSamples.withApp1(manySegments, new byte[10]);
        }
        for (byte[] content : List.of(progressive, MediaSamples.withExtraScans(progressive, 40), manySegments)) {
            assertThat(process(FileType.JPEG, content).media()).isEqualTo(new MediaInfo(120, 80, null));
        }
    }

    @ParameterizedTest(name = "{0}x{1}，{2} 字节 / 像素 → {3}")
    @CsvSource({
        // 4.4「典型文件」表
        "4000,3000,3,1",
        "8192,6144,3,2",
        "1599,20000,8,2",
        // 像素数边界：1600 万整不取样，多一行则取样（宽度足够时）
        "4000,4000,4,1",
        "4000,4001,3,2",
        // 宽度不足 1600：不取样
        "1599,20000,4,1",
        "750,20000,3,1",
        "100,80,4,1",
        // 1024 × 16384 × 8 恰为 128 MiB，多一行则加大步长
        "1024,16384,8,1",
        "1024,16385,8,2"
    })
    @DisplayName("取样步长：典型图片与边界")
    void samplingStep(int width, int height, int bytesPerPixel, int step) {
        assertThat(ImageProcessor.samplingStep(width, height, width, bytesPerPixel))
                .isEqualTo(step);
    }

    @ParameterizedTest
    @CsvSource({"1000,1", "20000,2"})
    @DisplayName("取样步长按显示方向的宽度限制，而不是存储的宽度")
    void samplingStepRespectsDisplayWidth(int displayWidth, int step) {
        assertThat(ImageProcessor.samplingStep(20_000, 1000, displayWidth, 3)).isEqualTo(step);
    }

    /** 与子进程相同：先改写，再处理改写后的文件。 */
    private ProcessedImage process(FileType type, byte[] content) throws IOException {
        Path sanitized = dir.resolve("sanitized");
        int orientation = ImageSanitizer.sanitize(Files.write(dir.resolve("sample"), content), sanitized, type);
        return ImageProcessor.process(sanitized, type, orientation);
    }

    private static void assertStripes(ProcessedImage image) throws IOException {
        assertThat(image.media()).isEqualTo(new MediaInfo(750, 10_000, null));
        BufferedImage shown = read(image.largeThumbnail());
        assertThat(shown.getWidth()).isEqualTo(750);
        assertThat(shown.getHeight()).isEqualTo(10_000);
        for (int x = 100; x < 120; x += 4) {
            assertThat(brightness(shown, x, 5000)).isLessThan(90);
            assertThat(brightness(shown, x + 2, 5000)).isGreaterThan(165);
        }
    }

    private static BufferedImage striped(int width, int height, IntBinaryOperator position) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        int[] samples = new int[width * height];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = position.applyAsInt(i % width, i / width) / 2 % 2 * 255;
        }
        image.getRaster().setSamples(0, 0, width, height, 0, samples);
        return image;
    }

    private static int[] filled(int length, int value) {
        int[] samples = new int[length];
        Arrays.fill(samples, value);
        return samples;
    }

    private static BufferedImage quadrants(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        Color[] colors = {Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW};
        for (int i = 0; i < colors.length; i++) {
            graphics.setColor(colors[i]);
            graphics.fillRect(i % 2 * width / 2, i / 2 * height / 2, width / 2, height / 2);
        }
        graphics.dispose();
        return image;
    }

    private static void assertColor(BufferedImage image, int x, int y, char color) {
        assertNear(
                image,
                x,
                y,
                switch (color) {
                    case 'R' -> Color.RED;
                    case 'G' -> Color.GREEN;
                    case 'B' -> Color.BLUE;
                    default -> Color.YELLOW;
                });
    }

    /** JPEG 有损，各通道允许少量偏差。 */
    private static void assertNear(BufferedImage image, int x, int y, Color expected) {
        Color actual = new Color(image.getRGB(x, y));
        int deviation = Math.max(
                Math.abs(actual.getRed() - expected.getRed()),
                Math.max(
                        Math.abs(actual.getGreen() - expected.getGreen()),
                        Math.abs(actual.getBlue() - expected.getBlue())));
        assertThat(deviation).as("(%d,%d) %s", x, y, actual).isLessThanOrEqualTo(6);
    }

    private static int brightness(BufferedImage image, int x, int y) {
        return new Color(image.getRGB(x, y)).getGreen();
    }

    private static void assertSize(byte[] thumbnail, int width, int height) throws IOException {
        BufferedImage image = read(thumbnail);
        assertThat(image.getWidth()).isEqualTo(width);
        assertThat(image.getHeight()).isEqualTo(height);
    }

    private static BufferedImage read(byte[] image) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(image));
    }
}
