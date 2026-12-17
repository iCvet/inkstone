package com.inkstone.system.media;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** JPEG 中校验需要、而解码器不给出的颜色通道数。 */
final class JpegHeader {

    private static final int SOF0 = 0xC0;
    private static final int SOF2 = 0xC2;
    private static final int SOS = 0xDA;

    private JpegHeader() {}

    /**
     * @param sanitized {@link JpegSanitizer} 的输出：帧头只可能是 SOF0～SOF2，第一个扫描段之前各段首尾相接
     * @return 颜色通道数；扫描段之前没有帧头时为 0（必然无法解码）
     */
    static int components(Path sanitized) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(sanitized)))) {
            in.skipNBytes(2);
            while (true) {
                int marker = in.readUnsignedShort() & 0xFF;
                int length = in.readUnsignedShort() - 2;
                if (marker >= SOF0 && marker <= SOF2) {
                    // 精度 1 字节、高 2 字节、宽 2 字节，然后是通道数
                    in.skipNBytes(5);
                    return in.readUnsignedByte();
                }
                if (marker == SOS) {
                    return 0;
                }
                in.skipNBytes(length);
            }
        }
    }
}
