package com.inkstone.system.media;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** webp 的白名单改写，规则见 api/system.md 4.5 第 5 条。 */
final class WebpSanitizer {

    private static final int FOUR_CC_LENGTH = 4;
    private static final int CHUNK_HEADER_LENGTH = 8;

    private static final int CANVAS_LENGTH = 10;
    private static final int FLAG_ICC = 0x20;
    private static final int FLAG_ALPHA = 0x10;

    private WebpSanitizer() {}

    static void sanitize(DataInputStream in, OutputStream target) throws IOException {
        in.skipNBytes(FOUR_CC_LENGTH);
        // 声明的长度大于实际文件时，下面的循环会读到文件末尾
        long remaining = readUnsignedInt(in) - FOUR_CC_LENGTH;
        in.skipNBytes(FOUR_CC_LENGTH);
        // 总长度写在最前面，所以保留的块先留在内存中（不超过上传的文件大小）
        ByteArrayOutputStream kept = new ByteArrayOutputStream();
        DataOutputStream chunks = new DataOutputStream(kept);
        byte[] fourCc = new byte[FOUR_CC_LENGTH];
        while (remaining > 0) {
            requireWithin(CHUNK_HEADER_LENGTH, remaining);
            in.readFully(fourCc);
            long length = readUnsignedInt(in);
            remaining -= CHUNK_HEADER_LENGTH;
            requireWithin(length, remaining);
            copyOrSkip(new String(fourCc, StandardCharsets.ISO_8859_1), length, in, chunks);
            remaining -= length;
            if (length % 2 != 0 && remaining > 0) {
                in.skipNBytes(1);
                remaining--;
            }
        }
        DataOutputStream out = new DataOutputStream(target);
        out.writeBytes("RIFF");
        writeInt(out, FOUR_CC_LENGTH + kept.size());
        out.writeBytes("WEBP");
        kept.writeTo(out);
    }

    private static void copyOrSkip(String type, long length, DataInputStream in, DataOutputStream out)
            throws IOException {
        switch (type) {
            case "VP8 ", "VP8L", "ALPH", "ICCP" -> {
                out.writeBytes(type);
                writeInt(out, (int) length);
                ImageSanitizer.copy(in, out, length);
                if (length % 2 != 0) {
                    out.write(0);
                }
            }
            case "VP8X" -> {
                if (length != CANVAS_LENGTH) {
                    throw MediaRejectedException.corrupted("webp canvas chunk of " + length + " bytes");
                }
                byte[] canvas = new byte[CANVAS_LENGTH];
                in.readFully(canvas);
                canvas[0] &= FLAG_ICC | FLAG_ALPHA;
                // 保留字节
                Arrays.fill(canvas, 1, 4, (byte) 0);
                out.writeBytes(type);
                writeInt(out, CANVAS_LENGTH);
                out.write(canvas);
            }
            // 动图不接受；不能留给解码前的检查，改写后的文件里已没有这两种块
            case "ANIM", "ANMF" -> throw MediaRejectedException.corrupted("animated webp");
            default -> in.skipNBytes(length);
        }
    }

    private static void requireWithin(long length, long remaining) {
        if (length > remaining) {
            throw MediaRejectedException.corrupted("webp chunk exceeds the riff length");
        }
    }

    private static long readUnsignedInt(DataInputStream in) throws IOException {
        return Integer.toUnsignedLong(Integer.reverseBytes(in.readInt()));
    }

    private static void writeInt(DataOutputStream out, int value) throws IOException {
        out.writeInt(Integer.reverseBytes(value));
    }
}
