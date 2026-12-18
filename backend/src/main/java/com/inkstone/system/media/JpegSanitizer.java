package com.inkstone.system.media;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;

/** jpg 的白名单改写，规则见 api/system.md 4.5 第 3 条。 */
final class JpegSanitizer {

    private static final int SOF0 = 0xC0;
    private static final int SOF1 = 0xC1;
    private static final int SOF2 = 0xC2;
    private static final int DHT = 0xC4;
    private static final int RST0 = 0xD0;
    private static final int RST7 = 0xD7;
    private static final int SOI = 0xD8;
    private static final int EOI = 0xD9;
    private static final int SOS = 0xDA;
    private static final int DQT = 0xDB;
    private static final int DRI = 0xDD;
    private static final int APP0 = 0xE0;
    private static final int APP1 = 0xE1;
    private static final int APP2 = 0xE2;
    private static final int APP14 = 0xEE;

    private static final byte[] JFIF_ID = ascii("JFIF\0");
    private static final byte[] EXIF_ID = ascii("Exif\0\0");
    private static final byte[] ICC_ID = ascii("ICC_PROFILE\0");
    private static final byte[] ADOBE_ID = ascii("Adobe");

    private static final int JFIF_LENGTH = 14;
    private static final int ADOBE_LENGTH = 12;

    /** 没有分辨率与内嵌缩略图的 JFIF 段内容。 */
    private static final byte[] MINIMAL_JFIF = HexFormat.of().parseHex("4a46494600010100000100010000");

    private final DataInputStream in;
    private final OutputStream out;

    /** 第一个扫描段之前保留的段。JFIF 与方向段要写在它们之前，却可能出现在它们之后，所以先留在内存中（不超过上传的文件大小）。 */
    private final ByteArrayOutputStream header = new ByteArrayOutputStream();

    private boolean hasJfif;
    private boolean hasExif;
    private int orientation = ExifOrientation.NORMAL;

    JpegSanitizer(DataInputStream in, OutputStream out) {
        this.in = in;
        this.out = out;
    }

    /** @return 方向，1～8 */
    int sanitize() throws IOException {
        // SOI，格式识别时已确认
        ImageSanitizer.copy(in, out, 2);
        int marker = nextMarker();
        while (marker != SOS && marker != EOI) {
            processHeaderSegment(marker);
            marker = nextMarker();
        }
        writeHeader();
        while (marker != EOI) {
            copyOrSkip(marker, out);
            marker = marker == SOS ? copyScanData() : nextMarker();
        }
        // 到此为止：动态照片的视频、多图的其余图等都在它之后
        out.write(0xFF);
        out.write(EOI);
        return orientation;
    }

    private void processHeaderSegment(int marker) throws IOException {
        switch (marker) {
            case APP0 -> {
                byte[] payload = readPayload();
                hasJfif |= payload.length >= JFIF_LENGTH && startsWith(payload, JFIF_ID);
            }
            case APP1 -> {
                byte[] payload = readPayload();
                if (!hasExif && startsWith(payload, EXIF_ID)) {
                    hasExif = true;
                    orientation = ExifOrientation.read(Arrays.copyOfRange(payload, EXIF_ID.length, payload.length));
                }
            }
            case APP2 -> {
                byte[] payload = readPayload();
                if (startsWith(payload, ICC_ID)) {
                    writeSegment(header, marker, payload);
                }
            }
            case APP14 -> {
                byte[] payload = readPayload();
                // 决定颜色转换方式，缺了会偏色
                if (payload.length >= ADOBE_LENGTH && startsWith(payload, ADOBE_ID)) {
                    writeSegment(header, marker, Arrays.copyOf(payload, ADOBE_LENGTH));
                }
            }
            default -> copyOrSkip(marker, header);
        }
    }

    private void writeHeader() throws IOException {
        // 有无 JFIF 影响解码器对颜色的判断，所以原来没有就不写
        if (hasJfif) {
            writeSegment(out, APP0, MINIMAL_JFIF);
        }
        if (orientation != ExifOrientation.NORMAL) {
            byte[] tiff = ExifOrientation.toTiff(orientation);
            byte[] payload = Arrays.copyOf(EXIF_ID, EXIF_ID.length + tiff.length);
            System.arraycopy(tiff, 0, payload, EXIF_ID.length, tiff.length);
            writeSegment(out, APP1, payload);
        }
        header.writeTo(out);
    }

    /** 图像结构段照抄到 {@code target}，其余去除。 */
    private void copyOrSkip(int marker, OutputStream target) throws IOException {
        switch (marker) {
            case SOF0, SOF1, SOF2, DHT, DQT, DRI, SOS -> writeSegment(target, marker, readPayload());
            // 第二个 SOI：很可能是段长有误而露出来的内嵌缩略图，不能当成主图。其余为解码器不支持的无损、算术编码等
            case SOI, 0xC3, 0xC5, 0xC6, 0xC7, 0xC9, 0xCA, 0xCB, 0xCD, 0xCE, 0xCF ->
                throw MediaRejectedException.corrupted("unsupported jpeg marker " + Integer.toHexString(marker));
            default -> {
                if (hasPayload(marker)) {
                    in.skipNBytes(readPayloadLength());
                }
            }
        }
    }

    /**
     * 照抄扫描段之后的压缩数据。标记码小于 {@code C0} 的也算数据：解码器遇到它们会跳过并继续，删去会改变像素。
     *
     * @return 结束数据的标记，它的两个字节没有写出
     */
    private int copyScanData() throws IOException {
        int previous = 0;
        while (true) {
            int value = in.readUnsignedByte();
            if (previous == 0xFF) {
                if (value >= SOF0 && value != 0xFF && !isRestart(value)) {
                    return value;
                }
                out.write(0xFF);
            }
            if (value != 0xFF) {
                out.write(value);
            }
            previous = value;
        }
    }

    /** 段与段之间的杂散字节在此跳过。 */
    private int nextMarker() throws IOException {
        int value;
        do {
            while (in.readUnsignedByte() != 0xFF) {
                // 杂散字节
            }
            do {
                value = in.readUnsignedByte();
            } while (value == 0xFF);
        } while (value == 0);
        return value;
    }

    private byte[] readPayload() throws IOException {
        byte[] payload = new byte[readPayloadLength()];
        in.readFully(payload);
        return payload;
    }

    private int readPayloadLength() throws IOException {
        int length = in.readUnsignedShort() - 2;
        if (length < 0) {
            throw MediaRejectedException.corrupted("jpeg segment length below 2");
        }
        return length;
    }

    private static void writeSegment(OutputStream target, int marker, byte[] payload) throws IOException {
        int length = payload.length + 2;
        target.write(0xFF);
        target.write(marker);
        target.write(length >> 8);
        target.write(length);
        target.write(payload);
    }

    private static boolean hasPayload(int marker) {
        return marker >= SOF0 && !isRestart(marker);
    }

    private static boolean isRestart(int marker) {
        return marker >= RST0 && marker <= RST7;
    }

    private static boolean startsWith(byte[] payload, byte[] id) {
        return payload.length >= id.length && Arrays.equals(payload, 0, id.length, id, 0, id.length);
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }
}
