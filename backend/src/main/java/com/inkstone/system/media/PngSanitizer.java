package com.inkstone.system.media;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.zip.CRC32;

/** png 的白名单改写，规则见 api/system.md 4.5 第 4 条。 */
final class PngSanitizer {

    private static final int SIGNATURE_LENGTH = 8;
    private static final int CRC_LENGTH = 4;

    private static final String IDAT = "IDAT";
    private static final String IEND = "IEND";
    private static final String EXIF = "eXIf";

    private static final Set<String> IMAGE_CHUNKS =
            Set.of("IHDR", "PLTE", "tRNS", IDAT, /* 动图 */ "acTL", "fcTL", "fdAT");

    /** 色彩块，规范要求位于图像数据之前；之后的解码器不认。 */
    private static final Set<String> COLOR_CHUNKS = Set.of("iCCP", "sRGB", "gAMA", "cHRM", "cICP", "mDCV", "cLLI");

    private PngSanitizer() {}

    /** @return 方向，1～8 */
    static int sanitize(DataInputStream in, OutputStream target) throws IOException {
        DataOutputStream out = new DataOutputStream(target);
        ImageSanitizer.copy(in, out, SIGNATURE_LENGTH);
        int orientation = ExifOrientation.NORMAL;
        boolean hasExif = false;
        boolean isBeforeImage = true;
        byte[] typeBytes = new byte[4];
        while (true) {
            long length = Integer.toUnsignedLong(in.readInt());
            in.readFully(typeBytes);
            String type = new String(typeBytes, StandardCharsets.ISO_8859_1);
            if (type.equals(IEND)) {
                in.skipNBytes(length);
                in.readInt();
                writeChunk(out, IEND, new byte[0]);
                return orientation;
            }
            if (type.equals(IDAT)) {
                isBeforeImage = false;
            }
            if (IMAGE_CHUNKS.contains(type) || isBeforeImage && COLOR_CHUNKS.contains(type)) {
                out.writeInt((int) length);
                out.write(typeBytes);
                ImageSanitizer.copy(in, out, length + CRC_LENGTH);
            } else if (type.equals(EXIF) && isBeforeImage && !hasExif) {
                // 浏览器按它旋转原图；图像数据之后的则被忽略
                hasExif = true;
                orientation = ExifOrientation.read(readData(in, length));
                in.readInt();
                if (orientation != ExifOrientation.NORMAL) {
                    writeChunk(out, EXIF, ExifOrientation.toTiff(orientation));
                }
            } else {
                in.skipNBytes(length + CRC_LENGTH);
            }
        }
    }

    /** 长度不可信：边读边分配，不按声明的长度一次分配。 */
    private static byte[] readData(DataInputStream in, long length) throws IOException {
        byte[] data = in.readNBytes((int) Math.min(length, Integer.MAX_VALUE));
        if (data.length < length) {
            throw new EOFException();
        }
        return data;
    }

    private static void writeChunk(DataOutputStream out, String type, byte[] data) throws IOException {
        byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        out.writeInt(data.length);
        out.write(typeBytes);
        out.write(data);
        out.writeInt((int) crc.getValue());
    }
}
