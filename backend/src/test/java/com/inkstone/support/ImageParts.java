package com.inkstone.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.system.domain.FileType;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.zip.CRC32;

/**
 * 按结构遍历图片，检查保存的文件只含 api/system.md 4.5 白名单中的内容（NFR-021）。与被测的改写程序各自独立实现：各部分必须首尾相接、正好
 * 到文件末尾，多一个字节也不通过。
 */
public final class ImageParts {

    private static final HexFormat HEX = HexFormat.of();

    private static final String JFIF_APP0 = "4a46494600010100000100010000";
    private static final String EXIF_ID = "457869660000";
    private static final String ORIENTATION_TIFF_HEAD = "4d4d002a000000080001011200030000000100";

    private static final Set<String> JPEG_IMAGE_SEGMENTS = Set.of("C0", "C1", "C2", "C4", "DB", "DD", "DA");
    private static final Set<String> PNG_IMAGE_CHUNKS =
            Set.of("IHDR", "PLTE", "tRNS", "IDAT", "IEND", "acTL", "fcTL", "fdAT");
    private static final Set<String> PNG_COLOR_CHUNKS = Set.of("iCCP", "sRGB", "gAMA", "cHRM", "cICP", "mDCV", "cLLI");
    private static final Set<String> WEBP_CHUNKS = Set.of("VP8X", "ALPH", "VP8 ", "VP8L", "ICCP");

    private ImageParts() {}

    /**
     * jpg 的一个标记段、png / webp 的一个块。
     *
     * @param type jpg 为标记码的两位十六进制，扫描段之后的压缩数据为 {@code scan}
     * @param data 不含长度、类型与 CRC
     */
    public record Part(String type, byte[] data) {}

    /** @param image 各部分首尾相接、没有尾部数据的图片 */
    public static List<Part> of(byte[] image) {
        return switch (FileType.detect(image).orElseThrow()) {
            case JPEG -> jpeg(ByteBuffer.wrap(image));
            case PNG -> png(ByteBuffer.wrap(image));
            case WEBP -> webp(ByteBuffer.wrap(image).order(ByteOrder.LITTLE_ENDIAN));
            case MP4 -> throw new IllegalArgumentException("not an image");
        };
    }

    /** 该类型的全部部分的内容，按文件中的顺序。 */
    public static List<byte[]> dataOf(byte[] image, String type) {
        return of(image).stream()
                .filter(part -> part.type().equals(type))
                .map(Part::data)
                .toList();
    }

    public static void assertOnlyWhitelisted(byte[] image) {
        List<Part> parts = of(image);
        switch (FileType.detect(image).orElseThrow()) {
            case JPEG -> assertJpeg(parts);
            case PNG -> assertPng(parts);
            case WEBP -> assertWebp(parts);
            case MP4 -> throw new IllegalArgumentException("not an image");
        }
        assertThat(new String(image, StandardCharsets.ISO_8859_1)).doesNotContain(PrivacySamples.PLANT);
    }

    private static void assertJpeg(List<Part> parts) {
        int index = 0;
        if (parts.get(index).type().equals("E0")) {
            assertThat(HEX.formatHex(parts.get(index++).data())).isEqualTo(JFIF_APP0);
        }
        if (parts.get(index).type().equals("E1")) {
            byte[] exif = parts.get(index++).data();
            assertThat(HEX.formatHex(exif, 0, 6)).isEqualTo(EXIF_ID);
            assertOrientationOnly(Arrays.copyOfRange(exif, 6, exif.length));
        }
        boolean isBeforeScan = true;
        for (Part part : parts.subList(index, parts.size())) {
            switch (part.type()) {
                case "E2" -> {
                    assertThat(isBeforeScan).isTrue();
                    assertThat(new String(part.data(), StandardCharsets.ISO_8859_1))
                            .startsWith("ICC_PROFILE\0");
                }
                case "EE" -> {
                    assertThat(isBeforeScan).isTrue();
                    assertThat(part.data()).hasSize(12).startsWith('A', 'd', 'o', 'b', 'e');
                }
                case "scan" -> isBeforeScan = false;
                default -> assertThat(part.type()).isIn(JPEG_IMAGE_SEGMENTS);
            }
        }
    }

    private static void assertPng(List<Part> parts) {
        boolean isBeforeImage = true;
        int exifCount = 0;
        for (Part part : parts) {
            isBeforeImage &= !part.type().equals("IDAT");
            if (part.type().equals("eXIf")) {
                assertThat(isBeforeImage).isTrue();
                assertThat(++exifCount).isEqualTo(1);
                assertOrientationOnly(part.data());
            } else if (PNG_COLOR_CHUNKS.contains(part.type())) {
                assertThat(isBeforeImage).as(part.type()).isTrue();
            } else {
                assertThat(part.type()).isIn(PNG_IMAGE_CHUNKS);
            }
        }
        assertThat(parts.getLast().data()).isEmpty();
    }

    private static void assertWebp(List<Part> parts) {
        for (Part part : parts) {
            assertThat(part.type()).isIn(WEBP_CHUNKS);
            if (part.type().equals("VP8X")) {
                assertThat(part.data()).hasSize(10);
                assertThat(part.data()[0] & ~0x30).as("flags").isZero();
                assertThat(Arrays.copyOfRange(part.data(), 1, 4)).containsOnly(0);
            }
        }
    }

    private static void assertOrientationOnly(byte[] tiff) {
        assertThat(HEX.formatHex(tiff)).matches(ORIENTATION_TIFF_HEAD + "0[2-8]000000000000");
    }

    private static List<Part> jpeg(ByteBuffer in) {
        List<Part> parts = new ArrayList<>();
        assertThat(in.getShort()).isEqualTo((short) 0xFFD8);
        while (true) {
            int marker = Short.toUnsignedInt(in.getShort());
            assertThat(marker).isBetween(0xFFC0, 0xFFFE);
            if (marker == 0xFFD9) {
                assertThat(in.remaining()).as("bytes after EOI").isZero();
                return parts;
            }
            parts.add(new Part("%02X".formatted(marker & 0xFF), take(in, Short.toUnsignedInt(in.getShort()) - 2)));
            if (marker == 0xFFDA) {
                int start = in.position();
                int end = start;
                while (in.get(end) != (byte) 0xFF || !isMarker(in.get(end + 1))) {
                    end++;
                }
                parts.add(new Part("scan", take(in, end - start)));
            }
        }
    }

    private static boolean isMarker(byte code) {
        int value = Byte.toUnsignedInt(code);
        return value >= 0xC0 && value != 0xFF && (value < 0xD0 || value > 0xD7);
    }

    private static List<Part> png(ByteBuffer in) {
        List<Part> parts = new ArrayList<>();
        take(in, 8);
        while (in.hasRemaining()) {
            assertThat(parts).noneMatch(part -> part.type().equals("IEND"));
            int length = in.getInt();
            byte[] type = take(in, 4);
            byte[] data = take(in, length);
            int storedCrc = in.getInt();
            Part part = new Part(new String(type, StandardCharsets.ISO_8859_1), data);
            // 其余的块连同 CRC 照抄，上传时就有误的保持原样
            if (part.type().equals("eXIf") || part.type().equals("IEND")) {
                CRC32 crc = new CRC32();
                crc.update(type);
                crc.update(data);
                assertThat(storedCrc).isEqualTo((int) crc.getValue());
            }
            parts.add(part);
        }
        assertThat(parts.getLast().type()).isEqualTo("IEND");
        return parts;
    }

    private static List<Part> webp(ByteBuffer in) {
        List<Part> parts = new ArrayList<>();
        take(in, 4);
        assertThat(in.getInt()).as("riff length").isEqualTo(in.limit() - 8);
        take(in, 4);
        while (in.hasRemaining()) {
            String type = new String(take(in, 4), StandardCharsets.ISO_8859_1);
            byte[] data = take(in, in.getInt());
            if (data.length % 2 != 0) {
                assertThat(in.get()).as("padding").isZero();
            }
            parts.add(new Part(type, data));
        }
        return parts;
    }

    private static byte[] take(ByteBuffer in, int length) {
        byte[] data = new byte[length];
        in.get(data);
        return data;
    }
}
