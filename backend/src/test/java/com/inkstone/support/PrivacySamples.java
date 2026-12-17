package com.inkstone.support;

import static com.inkstone.support.MediaSamples.ascii;
import static com.inkstone.support.MediaSamples.concat;
import static com.inkstone.support.MediaSamples.pngChunk;

import java.awt.color.ColorSpace;
import java.awt.color.ICC_Profile;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * 在图片中植入位置、时间、设备、作者等信息（NFR-021）。每个文字字段的值都以 {@link #PLANT} 开头，因此在整个文件中搜索它就能发现任何残留；
 * 全部由代码生成，不含真实照片。
 */
public final class PrivacySamples {

    public static final String PLANT = "INK-PLANT";

    /** {@link #exif} 的这个方向值表示不写方向标签。 */
    public static final int NO_ORIENTATION = 0;

    private static final int TYPE_ASCII = 2;
    private static final int TYPE_SHORT = 3;
    private static final int TYPE_LONG = 4;
    private static final int TYPE_RATIONAL = 5;

    private PrivacySamples() {}

    /** 含全部种类元数据与尾部数据的 jpg；像素与 {@code plain} 相同。 */
    public static byte[] jpeg(byte[] plain, int orientation, ByteOrder order) {
        return concat(
                insertAfterSoi(
                        plain,
                        segment(0xE1, exifPayload(orientation, order, MediaSamples.jpeg(16, 12))),
                        otherJpegMetadata(),
                        iccSegments()),
                tail());
    }

    /** 同上，没有内嵌缩略图与尾部数据：EXIF 段长错误或 EOI 损坏时，它们会使结果不确定。 */
    public static byte[] jpegWithoutThumbnail(byte[] plain, int orientation) {
        return insertAfterSoi(
                plain,
                segment(0xE1, exifPayload(orientation, ByteOrder.BIG_ENDIAN, null)),
                otherJpegMetadata(),
                iccSegments());
    }

    private static byte[] otherJpegMetadata() {
        return concat(
                segment(0xE1, planted("http://ns.adobe.com/xap/1.0/\0", "xmp")),
                segment(0xED, planted("Photoshop 3.0\0", "iptc")),
                segment(0xFE, planted("", "comment")),
                // 多图格式的索引与 ICC 用同一种标记
                segment(0xE2, planted("MPF\0", "mpf")),
                // 没见过的私有数据
                segment(0xE5, planted("", "vendor")),
                segment(0xF0, planted("", "reserved")),
                // 段与段之间的杂散字节与填充
                planted("", "stray"),
                new byte[] {(byte) 0xFF, 0, (byte) 0xFF, (byte) 0xFF});
    }

    /** ICC 配置拆为两段的 APP2，逐字节保留。 */
    public static byte[] iccSegments() {
        byte[] icc = icc();
        int half = icc.length / 2;
        return concat(
                segment(0xE2, concat(ascii("ICC_PROFILE\0"), new byte[] {1, 2}, Arrays.copyOf(icc, half))),
                segment(
                        0xE2,
                        concat(ascii("ICC_PROFILE\0"), new byte[] {2, 2}, Arrays.copyOfRange(icc, half, icc.length))));
    }

    /** 含全部种类元数据与尾部数据的 png；{@code beforeImage} 放在 IHDR 之后、其他元数据之前。 */
    public static byte[] png(byte[] plain, byte[]... beforeImage) {
        // 签名 8 字节 + IHDR 25 字节；结尾的 IEND 12 字节
        return concat(
                Arrays.copyOf(plain, 33),
                concat(beforeImage),
                pngMetadata("head"),
                Arrays.copyOfRange(plain, 33, plain.length - 12),
                pngMetadata("end"),
                Arrays.copyOfRange(plain, plain.length - 12, plain.length),
                tail());
    }

    private static byte[] pngMetadata(String position) {
        byte[] text = planted("", position);
        return concat(
                pngChunk("tEXt", concat(ascii("Author\0"), text)),
                pngChunk("zTXt", concat(ascii("Comment\0\0"), deflate(text))),
                pngChunk("iTXt", concat(ascii("XML:com.adobe.xmp\0\0\0\0\0"), text)),
                pngChunk("tIME", new byte[] {0x07, (byte) 0xEA, 12, 17, 10, 0, 0}),
                pngChunk("pHYs", new byte[] {0, 0, 11, 19, 0, 0, 11, 19, 1}),
                pngChunk("sBIT", new byte[] {8, 8, 8}),
                pngChunk("bKGD", new byte[6]),
                pngChunk("vpAg", text));
    }

    public static byte[] pngIcc() {
        return pngChunk("iCCP", concat(ascii("profile\0\0"), deflate(icc())));
    }

    public static byte[] pngExif(int orientation) {
        return pngChunk("eXIf", exif(orientation, ByteOrder.LITTLE_ENDIAN, null));
    }

    /** 含 EXIF、XMP、未知块与尾部数据的扩展格式 webp。 */
    public static byte[] webp(byte[] plain, int canvasWidth, int canvasHeight) {
        byte[] chunks = Arrays.copyOfRange(plain, 12, plain.length);
        boolean isExtended = new String(chunks, 0, 4, StandardCharsets.US_ASCII).equals("VP8X");
        byte[] canvas = isExtended
                ? Arrays.copyOf(chunks, 18)
                : MediaSamples.chunk("VP8X", canvas(canvasWidth, canvasHeight, 0));
        // 标志：ICC、EXIF、XMP
        canvas[8] |= 0x20 | 0x08 | 0x04;
        return concat(
                MediaSamples.riff(concat(
                        canvas,
                        MediaSamples.chunk("ICCP", icc()),
                        MediaSamples.chunk("JUNK", planted("", "junk")),
                        isExtended ? Arrays.copyOfRange(chunks, 18, chunks.length) : chunks,
                        MediaSamples.chunk("EXIF", exif(6, ByteOrder.LITTLE_ENDIAN, null)),
                        MediaSamples.chunk("XMP ", planted("<x:xmpmeta>", "xmp")))),
                tail());
    }

    public static byte[] canvas(int width, int height, int flags) {
        byte[] canvas = ByteBuffer.allocate(16)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putInt(flags)
                .putInt(width - 1)
                .putInt(7, height - 1)
                .array();
        return Arrays.copyOf(canvas, 10);
    }

    /** 24 × 16 的有损 webp（程序画的渐变，Pillow 编码）：JDK 没有 webp 编码器。 */
    public static byte[] lossyWebp() {
        return Base64.getDecoder()
                .decode("UklGRlgAAABXRUJQVlA4IEwAAACQAwCdASoYABAAP83Y42Y/ta8nMAgD8DmJbACdMoR3AII738OIAP7kDr7RB0pGCkGb"
                        + "Db8jJ/16Pc5sJmvJ1m1cyQs1ZW8RwDNU4AAA");
    }

    /** 同上，带透明通道（VP8X + ALPH + VP8）。 */
    public static byte[] transparentWebp() {
        return Base64.getDecoder()
                .decode("UklGRp4AAABXRUJQVlA4WAoAAAAQAAAAFwAADwAAQUxQSCYAAAABfyAQSELYX3iFiEgdzAJAoxBLLLHEEksssQxhd0T/"
                        + "A5TTHSj/DFZQOCBSAAAAsAMAnQEqGAAQAD/N2ONmP7WvJzAIA/A5iWwAnTKEdwCCHNxHmcAA/uQoBd0lAz3GetI3MBdy"
                        + "GapBSWQV+21j7ztFarnkmWY4mERHHl2yd7oAAA==");
    }

    public static byte[] icc() {
        return ICC_Profile.getInstance(ColorSpace.CS_sRGB).getData();
    }

    /** 用注释段把 jpg 补到恰好 {@code size} 字节。 */
    public static byte[] paddedTo(byte[] jpeg, int size) {
        ByteArrayOutputStream padding = new ByteArrayOutputStream();
        int remaining = size - jpeg.length;
        while (remaining > 0) {
            // 段至少 4 字节：不给下一段留下更少的余数
            int length = remaining <= 60_000 ? remaining : Math.min(60_000, remaining - 4);
            padding.writeBytes(segment(0xFE, new byte[length - 4]));
            remaining -= length;
        }
        return insertAfterSoi(jpeg, padding.toByteArray());
    }

    public static byte[] insertAfterSoi(byte[] jpeg, byte[]... segments) {
        return concat(Arrays.copyOf(jpeg, 2), concat(segments), Arrays.copyOfRange(jpeg, 2, jpeg.length));
    }

    public static byte[] segment(int marker, byte[] payload) {
        return concat(
                new byte[] {(byte) 0xFF, (byte) marker},
                ByteBuffer.allocate(2).putShort((short) (payload.length + 2)).array(),
                payload);
    }

    private static byte[] exifPayload(int orientation, ByteOrder order, byte[] thumbnail) {
        return concat(ascii("Exif\0\0"), exif(orientation, order, thumbnail));
    }

    /**
     * EXIF 的 TIFF 结构：位置、时间、设备、软件、作者、版权、描述、方向与内嵌缩略图。主目录放在最后，所以末尾是文字。
     *
     * @param orientation {@link #NO_ORIENTATION} 为不写，可以是非法值
     * @param thumbnail 为 null 时没有内嵌缩略图
     */
    public static byte[] exif(int orientation, ByteOrder order, byte[] thumbnail) {
        Tiff tiff = new Tiff(order);
        int gps = tiff.directory(
                new TreeMap<>(Map.of(
                        1,
                        "N",
                        2,
                        new int[] {31, 1, 13, 1, 4944, 100},
                        3,
                        "E",
                        4,
                        new int[] {121, 1, 28, 1, 2532, 100},
                        0x1D,
                        PLANT + "-gps-date")),
                0);
        int thumbnailDirectory = 0;
        if (thumbnail != null) {
            int data = tiff.append(thumbnail);
            thumbnailDirectory = tiff.directory(new TreeMap<>(Map.of(0x0201, data, 0x0202, thumbnail.length)), 0);
        }
        TreeMap<Integer, Object> main = new TreeMap<>(Map.of(
                0x010E, PLANT + "-description",
                0x010F, PLANT + "-make",
                0x0110, PLANT + "-model",
                0x0131, PLANT + "-software",
                0x0132, PLANT + "-2026:12:17 10:00:00",
                0x013B, PLANT + "-artist",
                0x8298, PLANT + "-copyright",
                0x8825, gps));
        if (orientation != NO_ORIENTATION) {
            main.put(0x0112, (short) orientation);
        }
        tiff.buffer.putInt(4, tiff.directory(main, thumbnailDirectory));
        return Arrays.copyOf(tiff.buffer.array(), tiff.buffer.position());
    }

    private static byte[] tail() {
        return concat(planted("", "tail"), MediaSamples.jpeg(16, 16));
    }

    private static byte[] planted(String prefix, String field) {
        return ascii(prefix + PLANT + "-" + field);
    }

    private static byte[] deflate(byte[] data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        // 不压缩：残留时能按明文搜到
        Deflater deflater = new Deflater(Deflater.NO_COMPRESSION);
        try (DeflaterOutputStream deflating = new DeflaterOutputStream(out, deflater)) {
            deflating.write(data);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            deflater.end();
        }
        return out.toByteArray();
    }

    /** 依次写入数据与目录，目录可以引用先写入的内容。 */
    private static final class Tiff {

        private final ByteBuffer buffer = ByteBuffer.allocate(64 * 1024);

        Tiff(ByteOrder order) {
            buffer.order(order);
            buffer.put(ascii(order == ByteOrder.LITTLE_ENDIAN ? "II" : "MM"))
                    .putShort((short) 42)
                    .putInt(0);
        }

        int append(byte[] data) {
            int offset = buffer.position();
            buffer.put(data);
            return offset;
        }

        /** @param entries 标签 → 值：String 为文字，Short、Integer 为整数，int[] 为分数 */
        int directory(TreeMap<Integer, Object> entries, int next) {
            int start = buffer.position();
            buffer.putShort((short) entries.size());
            int values = start + 2 + entries.size() * 12 + 4;
            for (Map.Entry<Integer, Object> entry : entries.entrySet()) {
                buffer.putShort(entry.getKey().shortValue());
                switch (entry.getValue()) {
                    case Short value ->
                        buffer.putShort((short) TYPE_SHORT)
                                .putInt(1)
                                .putShort(value)
                                .putShort((short) 0);
                    case Integer value ->
                        buffer.putShort((short) TYPE_LONG).putInt(1).putInt(value);
                    case int[] rationals -> {
                        buffer.putShort((short) TYPE_RATIONAL)
                                .putInt(rationals.length / 2)
                                .putInt(values);
                        for (int number : rationals) {
                            buffer.putInt(values, number);
                            values += 4;
                        }
                    }
                    default -> {
                        byte[] text = ascii(entry.getValue() + "\0");
                        buffer.putShort((short) TYPE_ASCII).putInt(text.length);
                        if (text.length <= 4) {
                            buffer.put(Arrays.copyOf(text, 4));
                        } else {
                            buffer.putInt(values).put(values, text);
                            values += text.length;
                        }
                    }
                }
            }
            buffer.putInt(next);
            buffer.position(values);
            return start;
        }
    }
}
