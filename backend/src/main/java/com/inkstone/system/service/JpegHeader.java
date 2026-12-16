package com.inkstone.system.service;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * JPEG 文件头中校验与缩略图需要、而解码器不给出的两项。不用 ImageIO 的元数据接口：它遇到不规范但能解码的文件会抛异常，方向就读不到了。
 *
 * @param components 颜色通道数；没有读到帧头时为 0（文件必然无法解码）
 * @param orientation EXIF 方向 1～8；没有、读不到或取值非法时为 1（不旋转，api/system.md 4.4）
 */
record JpegHeader(int components, int orientation) {

    private static final int DEFAULT_ORIENTATION = 1;
    private static final int ORIENTATION_TAG = 0x0112;
    private static final int TYPE_SHORT = 3;
    private static final byte[] EXIF_ID = "Exif\0\0".getBytes(StandardCharsets.US_ASCII);

    /** 逐段读到图像数据之前为止，只在内存中保留 EXIF 段（至多 64KB）。 */
    static JpegHeader read(Path file) throws IOException {
        int components = 0;
        int orientation = DEFAULT_ORIENTATION;
        boolean isExifFound = false;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            in.skipNBytes(2);
            for (int marker = nextMarker(in); !isEndOfHeader(marker); marker = nextMarker(in)) {
                if (!hasPayload(marker)) {
                    continue;
                }
                int length = in.readUnsignedShort() - 2;
                if (length < 0) {
                    break;
                }
                if (marker == 0xE1 && !isExifFound) {
                    ByteBuffer segment = ByteBuffer.wrap(in.readNBytes(length));
                    if (segment.remaining() > EXIF_ID.length
                            && segment.slice(0, EXIF_ID.length).equals(ByteBuffer.wrap(EXIF_ID))) {
                        isExifFound = true;
                        orientation =
                                orientation(segment.position(EXIF_ID.length).slice());
                    }
                } else if (isFrameHeader(marker) && length >= 6) {
                    // 精度 1 字节、高 2 字节、宽 2 字节，然后是通道数
                    in.skipNBytes(5);
                    components = in.readUnsignedByte();
                    in.skipNBytes(length - 6);
                } else {
                    in.skipNBytes(length);
                }
            }
        } catch (EOFException truncated) {
            // 截断的文件由解码器判定，这里返回已读到的内容
        }
        return new JpegHeader(components, orientation);
    }

    /** 方向 5～8 含 90° / 270° 旋转，显示时宽高互换。 */
    static boolean isTransposed(int orientation) {
        return orientation >= 5;
    }

    private static int nextMarker(DataInputStream in) throws IOException {
        int value = in.readUnsignedByte();
        while (value != 0xFF) {
            value = in.readUnsignedByte();
        }
        while (value == 0xFF) {
            value = in.readUnsignedByte();
        }
        return value;
    }

    /** SOS（其后是图像数据）或 EOI。 */
    private static boolean isEndOfHeader(int marker) {
        return marker == 0xDA || marker == 0xD9;
    }

    private static boolean hasPayload(int marker) {
        return marker > 0x01 && (marker < 0xD0 || marker > 0xD8);
    }

    /** SOF0～SOF15，其中 C4、C8、CC 另有用途。 */
    private static boolean isFrameHeader(int marker) {
        return marker >= 0xC0 && marker <= 0xCF && marker != 0xC4 && marker != 0xC8 && marker != 0xCC;
    }

    /** @param tiff EXIF 段中的 TIFF 结构；方向在第一个目录（IFD0）中 */
    private static int orientation(ByteBuffer tiff) {
        try {
            tiff.order(tiff.getShort(0) == 0x4949 ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
            int directory = tiff.getInt(4);
            int entries = Short.toUnsignedInt(tiff.getShort(directory));
            for (int entry = directory + 2; entries > 0; entries--, entry += 12) {
                if (Short.toUnsignedInt(tiff.getShort(entry)) == ORIENTATION_TAG) {
                    int value = tiff.getShort(entry + 2) == TYPE_SHORT ? tiff.getShort(entry + 8) : 0;
                    return value >= 1 && value <= 8 ? value : DEFAULT_ORIENTATION;
                }
            }
        } catch (IndexOutOfBoundsException malformed) {
            // 结构损坏：按没有方向处理
        }
        return DEFAULT_ORIENTATION;
    }
}
