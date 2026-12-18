package com.inkstone.system.media;

import static com.inkstone.support.MediaSamples.ascii;
import static com.inkstone.support.MediaSamples.concat;
import static com.inkstone.support.MediaSamples.pngChunk;
import static com.inkstone.support.PrivacySamples.insertAfterSoi;
import static com.inkstone.support.PrivacySamples.segment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIOException;

import com.inkstone.support.ImageParts;
import com.inkstone.support.ImagePixels;
import com.inkstone.support.MediaSamples;
import com.inkstone.support.PrivacySamples;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaResult;
import com.inkstone.system.domain.MediaResult.Status;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** NFR-021、REQ-008-AC7 / AC8 / AC10：按白名单改写图片（api/system.md 4.5 第 3～5、7 条）。 */
class ImageSanitizerTest {

    private static final int MAX_UPLOAD_BYTES = 10 * 1024 * 1024;

    /** 只含方向的 TIFF 结构，方向值所在的两位十六进制之前。 */
    private static final String ORIENTATION_TIFF_HEAD = "4d4d002a000000080001011200030000000100";

    @TempDir
    Path dir;

    @Nested
    class Jpeg {

        /** JDK 编码器的输出：SOI 2 字节 + JFIF 段 18 字节，然后是图像结构段。 */
        private static final byte[] PLAIN = MediaSamples.jpeg(120, 80);

        private static final byte[] IMAGE_ONLY =
                concat(Arrays.copyOf(PLAIN, 2), Arrays.copyOfRange(PLAIN, 20, PLAIN.length));
        private static final byte[] MINIMAL_JFIF = HexFormat.of().parseHex("ffe000104a46494600010100000100010000");
        private static final byte[] SOI = {(byte) 0xFF, (byte) 0xD8};
        private static final byte[] EOI = {(byte) 0xFF, (byte) 0xD9};

        @ParameterizedTest(name = "方向 {0}")
        @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, PrivacySamples.NO_ORIENTATION, 9, 99, -1})
        @DisplayName("REQ-008-AC7 只剩图像、ICC、固定的 JFIF 与方向（2～8），像素不变；大小端一致")
        void keepsOnlyImageAndOrientation(int orientation) throws IOException {
            boolean isRotated = orientation >= 2 && orientation <= 8;
            byte[] expected = insertAfterSoi(
                    IMAGE_ONLY,
                    MINIMAL_JFIF,
                    isRotated ? minimalExif(orientation) : new byte[0],
                    PrivacySamples.iccSegments());
            for (ByteOrder order : List.of(ByteOrder.BIG_ENDIAN, ByteOrder.LITTLE_ENDIAN)) {
                byte[] upload = PrivacySamples.jpeg(PLAIN, orientation, order);
                assertSanitizedAs(upload, expected, isRotated ? orientation : 1);
                ImagePixels.assertSame(expected, upload);
            }
        }

        @Test
        @DisplayName("只取第一个 EXIF 段的方向；扫描段之后的 EXIF、JFIF、ICC、Adobe 一律去除")
        void ignoresLaterMetadata() throws IOException {
            byte[] image =
                    insertAfterSoi(Arrays.copyOf(IMAGE_ONLY, IMAGE_ONLY.length - 2), minimalExif(3), minimalExif(6));
            byte[] upload = concat(
                    image,
                    minimalExif(8),
                    MINIMAL_JFIF,
                    PrivacySamples.iccSegments(),
                    segment(0xEE, concat(ascii("Adobe"), new byte[7])),
                    EOI);
            assertSanitizedAs(upload, insertAfterSoi(IMAGE_ONLY, minimalExif(3)), 3);
        }

        @Test
        @DisplayName("没有 JFIF 段的 4:4:4 图片不补 JFIF；Adobe 段只留 12 字节：颜色解释不变，像素相同")
        void keepsColorInterpretation() throws IOException {
            byte[] plain = jpegWithoutJfif();
            assertThat(ImageParts.dataOf(plain, "E0")).isEmpty();
            // 帧头：精度 1 字节、高宽各 2、通道数 1，然后每个通道为编号、取样比、量化表
            byte[] frame = ImageParts.dataOf(plain, "C0").getFirst();
            assertThat(new int[] {frame[5], frame[7], frame[10], frame[13]}).containsExactly(3, 0x11, 0x11, 0x11);
            byte[] commented = insertAfterSoi(plain, segment(0xFE, ascii(PrivacySamples.PLANT)));
            assertSanitizedAs(commented, plain, 1);

            for (int transform = 0; transform <= 1; transform++) {
                byte[] adobe = concat(ascii("Adobe"), new byte[] {0, 100, 0, 0, 0, 0, (byte) transform});
                byte[] upload = insertAfterSoi(plain, segment(0xEE, concat(adobe, ascii(PrivacySamples.PLANT))));
                byte[] expected = insertAfterSoi(plain, segment(0xEE, adobe));
                assertSanitizedAs(upload, expected, 1);
                ImagePixels.assertSame(expected, upload);
            }
            assertSanitizedAs(insertAfterSoi(plain, segment(0xEE, ascii("Adobe123456"))), plain, 1);
        }

        @Test
        @DisplayName("JFIF 段的分辨率与内嵌缩略图去除，JFXX 段去除")
        void rebuildsJfif() throws IOException {
            byte[] jfif = concat(
                    ascii("JFIF\0"),
                    new byte[] {1, 2, 1, 1, 44, 1, 44, 2, 2},
                    Arrays.copyOf(ascii(PrivacySamples.PLANT), 12));
            byte[] upload = insertAfterSoi(
                    IMAGE_ONLY, segment(0xE0, jfif), segment(0xE0, ascii("JFXX\0" + PrivacySamples.PLANT)));
            assertSanitizedAs(upload, insertAfterSoi(IMAGE_ONLY, MINIMAL_JFIF), 1);
        }

        @Test
        @DisplayName("渐进式：扫描段之间的附加段去除，其余照抄")
        void cleansBetweenScans() throws IOException {
            byte[] plain = MediaSamples.progressiveJpeg(120, 80);
            ByteArrayOutputStream upload = new ByteArrayOutputStream();
            int start = 0;
            for (int i = 0; i < plain.length - 1; i++) {
                if (plain[i] == (byte) 0xFF && plain[i + 1] == (byte) 0xDA) {
                    upload.write(plain, start, i - start);
                    upload.writeBytes(segment(0xFE, ascii(PrivacySamples.PLANT)));
                    upload.writeBytes(segment(0xDC, new byte[2]));
                    start = i;
                }
            }
            upload.write(plain, start, plain.length - start);

            assertThat(ImageParts.dataOf(plain, "scan")).hasSizeGreaterThan(5);
            byte[] expected = sanitize(FileType.JPEG, plain).image();
            assertSanitizedAs(upload.toByteArray(), expected, 1);
            ImagePixels.assertSame(expected, plain);
        }

        @Test
        @DisplayName("压缩数据中的 FF 00、RST、填充的 FF 与 C0 以下的标记都是数据，逐字节照抄")
        void copiesScanDataVerbatim() throws IOException {
            byte[] data = HexFormat.of().parseHex("12ff00ffd0ffd7ff0134ffbfffff0056ffff");
            byte[] image = concat(SOI, segment(0xDA, new byte[6]), data, EOI);
            assertSanitizedAs(image, image, 1);
        }

        @Test
        @DisplayName("REQ-008-AC10 P5a：EXIF 内部偏移越界 → 成功，整段去除，像素不变")
        void dropsMalformedExif() throws IOException {
            byte[] exif = PrivacySamples.exif(6, ByteOrder.BIG_ENDIAN, MediaSamples.jpeg(16, 12));
            int mainDirectory = ByteBuffer.wrap(exif).getInt(4);
            // 主目录有 9 项，最后一项是位置目录的偏移，其后是下一个目录（内嵌缩略图）的偏移
            int gpsOffset = mainDirectory + 2 + 8 * 12 + 8;
            for (int field : new int[] {4, gpsOffset, gpsOffset + 4}) {
                byte[] malformed = exif.clone();
                ByteBuffer.wrap(malformed).putInt(field, 0x7FFFFFF0);
                byte[] upload = insertAfterSoi(PLAIN, segment(0xE1, concat(ascii("Exif\0\0"), malformed)));
                int orientation = field == 4 ? 1 : 6;
                byte[] expected = insertAfterSoi(
                        IMAGE_ONLY, MINIMAL_JFIF, orientation == 1 ? new byte[0] : minimalExif(orientation));
                assertSanitizedAs(upload, expected, orientation);
                ImagePixels.assertSame(expected, upload);
            }
        }

        @Test
        @DisplayName("REQ-008-AC10 P5b：EXIF 段长越过文件末尾 → 26008")
        void rejectsSegmentBeyondFile() {
            byte[] upload = PrivacySamples.jpegWithoutThumbnail(PLAIN, 6);
            assertThat(upload).hasSizeLessThan(60_000);
            assertCorrupted(() -> process(FileType.JPEG, withExifLength(upload, 0xFFFF)));
        }

        @Test
        @DisplayName("REQ-008-AC10 P5c：EXIF 段长错误但仍在文件内 → 能解码则成功且无残留，否则 26008")
        void toleratesWrongSegmentLength() throws IOException {
            byte[] upload = PrivacySamples.jpegWithoutThumbnail(PLAIN, 6);
            int length = Short.toUnsignedInt(ByteBuffer.wrap(upload).getShort(4));
            byte[] tooShort = withExifLength(upload, length - 8);
            byte[] sanitized = process(FileType.JPEG, tooShort);
            ImageParts.assertOnlyWhitelisted(sanitized);
            ImagePixels.assertSame(sanitized, tooShort);

            // 越过帧头，落入压缩数据
            int scan = new String(upload, StandardCharsets.ISO_8859_1).indexOf("ÿÚ");
            assertCorrupted(() -> process(FileType.JPEG, withExifLength(upload, scan + 100)));
        }

        @Test
        @DisplayName("第二个 SOI（如段长有误而露出的内嵌缩略图）→ 26008，不会把缩略图当主图")
        void rejectsSecondSoi() {
            byte[] upload = PrivacySamples.jpeg(PLAIN, 6, ByteOrder.BIG_ENDIAN);
            assertCorrupted(() -> sanitize(FileType.JPEG, withExifLength(upload, 100)));
            assertCorrupted(() -> sanitize(FileType.JPEG, insertAfterSoi(PLAIN, SOI)));
            byte[] afterScan = concat(Arrays.copyOf(PLAIN, PLAIN.length - 2), SOI, EOI);
            assertCorrupted(() -> sanitize(FileType.JPEG, afterScan));
        }

        @Test
        @DisplayName("段长小于 2、解码器不支持的帧头 → 26008")
        void rejectsUnsupportedStructure() {
            for (int marker : new int[] {0xE1, 0xFE, 0xDB}) {
                for (int length = 0; length < 2; length++) {
                    byte[] segment = {(byte) 0xFF, (byte) marker, 0, (byte) length};
                    assertCorrupted(() -> sanitize(FileType.JPEG, insertAfterSoi(PLAIN, segment)));
                }
            }
            for (int marker : new int[] {0xC3, 0xC5, 0xC6, 0xC7, 0xC9, 0xCA, 0xCB, 0xCD, 0xCE, 0xCF}) {
                byte[] frame = segment(marker, new byte[15]);
                assertCorrupted(() -> sanitize(FileType.JPEG, insertAfterSoi(PLAIN, frame)));
            }
        }

        @Test
        @DisplayName("REQ-008-AC10 P6：在任何位置截断（含只缺 EOI）→ 26008")
        void rejectsTruncation() {
            assertEveryPrefixCorrupted(FileType.JPEG, PrivacySamples.jpegWithoutThumbnail(PLAIN, 6));
        }

        @Test
        @DisplayName("首个 EOI 之前没有图像 → 26008，其后的图像不采用")
        void rejectsImageAfterEoi() {
            assertCorrupted(() -> process(FileType.JPEG, concat(SOI, EOI, PLAIN)));
        }

        private static byte[] minimalExif(int orientation) {
            return HexFormat.of()
                    .parseHex("ffe10022457869660000" + ORIENTATION_TIFF_HEAD + "0" + orientation + "000000000000");
        }

        /** EXIF 是 {@code jpeg} 的第一个段。 */
        private static byte[] withExifLength(byte[] jpeg, int length) {
            byte[] changed = jpeg.clone();
            ByteBuffer.wrap(changed).putShort(4, (short) length);
            return changed;
        }

        /** 直接写出 3 通道数据：编码器不写 JFIF，也不降低色度的取样比。 */
        private static byte[] jpegWithoutJfif() throws IOException {
            BufferedImage picture = ImageIO.read(new ByteArrayInputStream(PLAIN));
            WritableRaster raster = Raster.createInterleavedRaster(
                    DataBuffer.TYPE_BYTE, picture.getWidth(), picture.getHeight(), 3, null);
            raster.setRect(picture.getRaster());
            ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (ImageOutputStream output = ImageIO.createImageOutputStream(out)) {
                writer.setOutput(output);
                writer.write(new IIOImage(raster, null, null));
            } finally {
                writer.dispose();
            }
            return out.toByteArray();
        }

        private void assertSanitizedAs(byte[] upload, byte[] expected, int orientation) throws IOException {
            ImageSanitizerTest.this.assertSanitizedAs(FileType.JPEG, upload, expected, orientation);
        }
    }

    @Nested
    class Png {

        /** JDK 编码器的输出：签名 8 字节 + IHDR 25 字节，然后是 IDAT，最后是 IEND 12 字节。 */
        private static final byte[] PLAIN = MediaSamples.png(120, 80);

        private static final byte[] END = pngChunk("IEND", new byte[0]);

        @Test
        @DisplayName("REQ-008-AC8 文字、时间等全部附加块与尾部数据去除，ICC 与像素不变")
        void keepsOnlyImageAndColor() throws IOException {
            byte[] upload = PrivacySamples.png(PLAIN, PrivacySamples.pngIcc());
            byte[] expected = withChunks(PrivacySamples.pngIcc(), new byte[0]);
            assertSanitizedAs(upload, expected, 1);
            ImagePixels.assertSame(expected, upload);
        }

        @Test
        @DisplayName("图像数据之前的色彩块照抄，之后的去除")
        void keepsColorChunksBeforeImageOnly() throws IOException {
            byte[] color = concat(
                    PrivacySamples.pngIcc(),
                    pngChunk("sRGB", new byte[1]),
                    pngChunk("gAMA", new byte[4]),
                    pngChunk("cHRM", new byte[32]),
                    pngChunk("cICP", new byte[4]),
                    pngChunk("mDCV", new byte[24]),
                    pngChunk("cLLI", new byte[8]));
            assertSanitizedAs(withChunks(color, color), withChunks(color, new byte[0]), 1);
        }

        @ParameterizedTest(name = "方向 {0}")
        @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, PrivacySamples.NO_ORIENTATION, 9})
        @DisplayName("REQ-008-AC8 图像数据之前的 eXIf 只留方向（2～8）")
        void keepsOrientation(int orientation) throws IOException {
            boolean isRotated = orientation >= 2 && orientation <= 8;
            byte[] expected = isRotated ? withChunks(minimalExif(orientation), new byte[0]) : PLAIN;
            byte[] upload = PrivacySamples.png(PLAIN, PrivacySamples.pngExif(orientation));
            assertSanitizedAs(upload, expected, isRotated ? orientation : 1);
        }

        @Test
        @DisplayName("只认图像数据之前的第一个 eXIf：其后的、图像数据之后的去除，第一个损坏时按没有方向")
        void ignoresOtherExif() throws IOException {
            byte[] exif = PrivacySamples.pngExif(6);
            assertSanitizedAs(withChunks(new byte[0], exif), PLAIN, 1);
            assertSanitizedAs(
                    withChunks(concat(PrivacySamples.pngExif(8), exif), exif),
                    withChunks(minimalExif(8), new byte[0]),
                    8);
            assertSanitizedAs(withChunks(concat(pngChunk("eXIf", ascii("MM")), exif), new byte[0]), PLAIN, 1);
        }

        @Test
        @DisplayName("动图 png 的 acTL / fcTL / fdAT 逐字节相同，方向同时保留")
        void keepsAnimation() throws IOException {
            byte[] control = pngChunk("acTL", new byte[] {0, 0, 0, 2, 0, 0, 0, 0});
            byte[] firstFrame = pngChunk("fcTL", new byte[26]);
            byte[] secondFrame =
                    pngChunk("fcTL", ByteBuffer.allocate(26).putInt(1).array());
            byte[] frameData = pngChunk(
                    "fdAT",
                    concat(
                            new byte[] {0, 0, 0, 2},
                            ImageParts.dataOf(PLAIN, "IDAT").getFirst()));
            byte[] text = pngChunk("tEXt", ascii("Author\0" + PrivacySamples.PLANT));

            byte[] upload = withChunks(
                    concat(control, PrivacySamples.pngExif(6), text, firstFrame), concat(secondFrame, text, frameData));
            byte[] expected = withChunks(concat(control, minimalExif(6), firstFrame), concat(secondFrame, frameData));
            assertSanitizedAs(upload, expected, 6);
        }

        @Test
        @DisplayName("REQ-008-AC8 调色板、16 位与半透明的 png 像素不变")
        void keepsPixels() throws IOException {
            BufferedImage indexed = new BufferedImage(40, 30, BufferedImage.TYPE_BYTE_INDEXED);
            BufferedImage gray16 = new BufferedImage(40, 30, BufferedImage.TYPE_USHORT_GRAY);
            BufferedImage translucent = new BufferedImage(40, 30, BufferedImage.TYPE_INT_ARGB);
            for (BufferedImage image : List.of(indexed, gray16, translucent)) {
                IntStream.range(0, 1200).forEach(i -> image.setRGB(i % 40, i / 40, i * 0x0ABCDEF1));
                byte[] plain = MediaSamples.encode(image, "png");
                byte[] sanitized =
                        sanitize(FileType.PNG, PrivacySamples.png(plain)).image();
                ImageParts.assertOnlyWhitelisted(sanitized);
                ImagePixels.assertSame(sanitized, plain);
            }
        }

        @Test
        @DisplayName("没有 IEND、块长越过文件末尾（含 4GB）、在任何位置截断 → 26008")
        void rejectsTruncation() {
            byte[] header = concat(PrivacySamples.pngIcc(), PrivacySamples.pngExif(6), pngChunk("tIME", new byte[7]));
            assertEveryPrefixCorrupted(FileType.PNG, withChunks(header, new byte[0]));
            for (String type : List.of("tEXt", "eXIf", "IDAT", "IEND")) {
                for (int length : new int[] {1000, Integer.MAX_VALUE, Integer.MIN_VALUE, -1}) {
                    byte[] chunk = ByteBuffer.allocate(12)
                            .putInt(length)
                            .put(ascii(type))
                            .array();
                    assertCorrupted(() -> sanitize(FileType.PNG, concat(Arrays.copyOf(PLAIN, 33), chunk)));
                }
            }
        }

        private static byte[] minimalExif(int orientation) {
            return pngChunk(
                    "eXIf", HexFormat.of().parseHex(ORIENTATION_TIFF_HEAD + "0" + orientation + "000000000000"));
        }

        /** 在 {@link #PLAIN} 的图像数据之前、之后插入块。 */
        private static byte[] withChunks(byte[] beforeImage, byte[] afterImage) {
            return concat(
                    Arrays.copyOf(PLAIN, 33),
                    beforeImage,
                    Arrays.copyOfRange(PLAIN, 33, PLAIN.length - END.length),
                    afterImage,
                    END);
        }

        private void assertSanitizedAs(byte[] upload, byte[] expected, int orientation) throws IOException {
            ImageSanitizerTest.this.assertSanitizedAs(FileType.PNG, upload, expected, orientation);
        }
    }

    @Nested
    class Webp {

        static Stream<Arguments> images() {
            return Stream.of(
                    Arguments.of("有损", PrivacySamples.lossyWebp(), 24, 16, 0x20),
                    Arguments.of("有损 + 透明", PrivacySamples.transparentWebp(), 24, 16, 0x30),
                    Arguments.of("无损", MediaSamples.webp(120, 80), 120, 80, 0x20));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("images")
        @DisplayName("REQ-008-AC8 EXIF、XMP、未知块与尾部数据去除，ICC 与像素不变，长度与标志重算；方向不保留")
        void keepsOnlyImageAndColor(String name, byte[] plain, int width, int height, int flags) throws IOException {
            byte[] upload = PrivacySamples.webp(plain, width, height);
            byte[] image = Arrays.copyOfRange(plain, flags == 0x30 ? 30 : 12, plain.length);
            byte[] expected = MediaSamples.riff(concat(
                    MediaSamples.chunk("VP8X", PrivacySamples.canvas(width, height, flags)),
                    MediaSamples.chunk("ICCP", PrivacySamples.icc()),
                    image));
            assertSanitizedAs(FileType.WEBP, upload, expected, 1);
            ImagePixels.assertSame(expected, upload);
            assertSanitizedAs(FileType.WEBP, plain, plain, 1);
        }

        @Test
        @DisplayName("奇数长度的块：填充字节写为 0，缺少最后一个填充字节也接受")
        void normalizesPadding() throws IOException {
            byte[] expected = MediaSamples.riff(MediaSamples.chunk("VP8L", new byte[17]));
            byte[] hidden = expected.clone();
            hidden[hidden.length - 1] = 'P';
            assertSanitizedAs(FileType.WEBP, hidden, expected, 1);
            byte[] unpadded = withRiffLength(Arrays.copyOf(expected, expected.length - 1));
            assertSanitizedAs(FileType.WEBP, unpadded, expected, 1);
        }

        @Test
        @DisplayName("画布块只保留 ICC 与透明两个标志，保留字节置 0，宽高照抄")
        void keepsOnlyDisplayFlags() throws IOException {
            byte[] canvas = PrivacySamples.canvas(300, 200, 0xFFFFFFFF);
            assertSanitizedAs(
                    FileType.WEBP,
                    MediaSamples.riff(MediaSamples.chunk("VP8X", canvas)),
                    MediaSamples.riff(MediaSamples.chunk("VP8X", PrivacySamples.canvas(300, 200, 0x30))),
                    1);
        }

        @Test
        @DisplayName("动图块、长度不为 10 的 VP8X → 26008")
        void rejectsUnsupportedStructure() {
            for (byte[] chunk : List.of(
                    MediaSamples.chunk("ANIM", new byte[6]),
                    MediaSamples.chunk("ANMF", new byte[16]),
                    MediaSamples.chunk("VP8X", new byte[8]),
                    MediaSamples.chunk("VP8X", new byte[12]))) {
                assertCorrupted(() -> sanitize(FileType.WEBP, MediaSamples.riff(chunk)));
            }
        }

        @Test
        @DisplayName("声明长度大于文件、块长越过声明长度（含 4GB）、剩余不足一个块头、在任何位置截断 → 26008")
        void rejectsTruncation() throws IOException {
            byte[] whole = sanitize(FileType.WEBP, PrivacySamples.webp(PrivacySamples.lossyWebp(), 24, 16))
                    .image();
            assertEveryPrefixCorrupted(FileType.WEBP, whole);
            for (int length : new int[] {17, Integer.MAX_VALUE, Integer.MIN_VALUE, -1}) {
                for (String type : List.of("EXIF", "VP8L")) {
                    byte[] chunk = MediaSamples.chunk(type, new byte[16]);
                    ByteBuffer.wrap(chunk).order(ByteOrder.LITTLE_ENDIAN).putInt(4, length);
                    assertCorrupted(() -> sanitize(FileType.WEBP, concat(MediaSamples.riff(chunk), new byte[100])));
                }
            }
            assertCorrupted(() -> sanitize(FileType.WEBP, MediaSamples.riff(new byte[7])));
        }
    }

    static Stream<Arguments> plantedSamples() {
        return Stream.of(
                Arguments.of(
                        FileType.JPEG, PrivacySamples.jpegWithoutThumbnail(MediaSamples.progressiveJpeg(40, 30), 6)),
                Arguments.of(FileType.JPEG, PrivacySamples.jpeg(MediaSamples.jpeg(40, 30), 6, ByteOrder.LITTLE_ENDIAN)),
                Arguments.of(FileType.PNG, PrivacySamples.png(MediaSamples.png(40, 30), PrivacySamples.pngExif(6))),
                Arguments.of(FileType.WEBP, PrivacySamples.webp(PrivacySamples.transparentWebp(), 24, 16)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("plantedSamples")
    @DisplayName("REQ-008-AC10 随机截断、随机改字节（固定种子）：要么成功且只剩白名单内容，要么 26008 / 26009")
    void mutatedContentNeverLeaks(FileType type, byte[] upload) throws IOException {
        Random random = new Random(20261217);
        int rounds = 400;
        int accepted = 0;
        for (int i = 0; i < rounds; i++) {
            boolean isTruncated = i % 5 == 0;
            byte[] mutated = Arrays.copyOf(
                    upload, isTruncated ? random.nextInt(FileType.HEAD_LENGTH + 1, upload.length) : upload.length);
            for (int changes = random.nextInt(4); changes > 0; changes--) {
                // 文件头由主进程先行识别，不改
                int position = random.nextInt(FileType.HEAD_LENGTH, mutated.length);
                mutated[position] = (byte) (random.nextInt(4) == 0 ? 0xFF : random.nextInt());
            }
            byte[] sanitized;
            try {
                sanitized = process(type, mutated);
            } catch (MediaRejectedException e) {
                assertThat(e.result().status()).isIn(Status.CORRUPTED, Status.TOO_LARGE);
                continue;
            }
            accepted++;
            ImageParts.assertOnlyWhitelisted(sanitized);
        }
        // 两种结局都出现过
        assertThat(accepted).isBetween(rounds / 10, rounds * 9 / 10);
    }

    static Stream<Arguments> floods() {
        byte[] jpeg = MediaSamples.jpeg(120, 80);
        // JDK 编码器写的 JFIF 版本号为 1.02，重建的固定为 1.01
        byte[] expectedJpeg = jpeg.clone();
        expectedJpeg[12] = 1;
        byte[] png = MediaSamples.png(120, 80);
        byte[] webp = MediaSamples.webp(120, 80);
        byte[] text = pngChunk("zTXt", concat(ascii("Comment\0\0"), new byte[20]));
        byte[] emptyChunk = MediaSamples.chunk("EXIF", new byte[0]);
        return Stream.of(
                Arguments.of("jpg 空注释段", flood(jpeg, 2, segment(0xFE, new byte[0])), expectedJpeg),
                Arguments.of("jpg 空 EXIF 段", flood(jpeg, 2, segment(0xE1, ascii("Exif\0\0"))), expectedJpeg),
                Arguments.of("jpg 填充字节", flood(jpeg, 2, new byte[] {(byte) 0xFF}), expectedJpeg),
                Arguments.of("png 空文本块", flood(png, 33, pngChunk("tEXt", new byte[0])), png),
                Arguments.of("png 空 eXIf", flood(png, 33, pngChunk("eXIf", new byte[0])), png),
                Arguments.of("png 压缩文本", flood(png, 33, text), png),
                Arguments.of("webp 空 EXIF", withRiffLength(flood(webp, 12, emptyChunk)), webp));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("floods")
    @Timeout(5)
    @DisplayName("接近 10MB、由大量附加段 / 块组成：很快去除，结果与没有它们时相同")
    void removesFloodsQuickly(String name, byte[] upload, byte[] expected) throws IOException {
        assertThat(upload).hasSizeGreaterThan(MAX_UPLOAD_BYTES - 100);
        assertSanitizedAs(FileType.detect(upload).orElseThrow(), upload, expected, 1);
    }

    @Test
    @DisplayName("写不出改写结果属于处理故障，不当作文件损坏")
    void propagatesWriteFailure() throws IOException {
        Path source = Files.write(dir.resolve("source"), MediaSamples.png(10, 10));
        Path target = dir.resolve("missing/target");
        assertThatIOException().isThrownBy(() -> ImageSanitizer.sanitize(source, target, FileType.PNG));
    }

    /** 在 {@code position} 处重复插入，直到接近上传大小的上限。 */
    private static byte[] flood(byte[] image, int position, byte[] repeated) {
        int count = (MAX_UPLOAD_BYTES - image.length) / repeated.length;
        ByteBuffer result = ByteBuffer.allocate(image.length + count * repeated.length);
        result.put(image, 0, position);
        for (int i = 0; i < count; i++) {
            result.put(repeated);
        }
        return result.put(image, position, image.length - position).array();
    }

    private static byte[] withRiffLength(byte[] webp) {
        ByteBuffer.wrap(webp).order(ByteOrder.LITTLE_ENDIAN).putInt(4, webp.length - 8);
        return webp;
    }

    private void assertSanitizedAs(FileType type, byte[] upload, byte[] expected, int orientation) throws IOException {
        Sanitized sanitized = sanitize(type, upload);
        assertThat(sanitized.image()).isEqualTo(expected);
        assertThat(sanitized.orientation()).isEqualTo(orientation);
        ImageParts.assertOnlyWhitelisted(sanitized.image());
    }

    private void assertEveryPrefixCorrupted(FileType type, byte[] upload) {
        // 靠近末尾逐字节，其余抽样
        for (int length = FileType.HEAD_LENGTH;
                length < upload.length;
                length += length < upload.length - 40 ? 13 : 1) {
            byte[] prefix = Arrays.copyOf(upload, length);
            assertCorrupted(() -> sanitize(type, prefix));
        }
    }

    private Sanitized sanitize(FileType type, byte[] upload) throws IOException {
        Path target = dir.resolve("target");
        int orientation = ImageSanitizer.sanitize(Files.write(dir.resolve("source"), upload), target, type);
        return new Sanitized(Files.readAllBytes(target), orientation);
    }

    /** 与子进程相同：改写后再解码。返回改写结果。 */
    private byte[] process(FileType type, byte[] upload) throws IOException {
        Sanitized sanitized = sanitize(type, upload);
        ImageProcessor.process(dir.resolve("target"), type, sanitized.orientation());
        return sanitized.image();
    }

    private static void assertCorrupted(ThrowingCallable call) {
        assertThatExceptionOfType(MediaRejectedException.class)
                .isThrownBy(call)
                .extracting(MediaRejectedException::result)
                .isEqualTo(MediaResult.corrupted());
    }

    /** @param orientation 返回给后续处理的方向 */
    private record Sanitized(byte[] image, int orientation) {}
}
