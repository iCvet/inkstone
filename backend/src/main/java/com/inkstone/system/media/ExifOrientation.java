package com.inkstone.system.media;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** EXIF 方向（1～8）的读取与重建。jpg 的 EXIF 段与 png 的 eXIf 块内容相同，都是一个 TIFF 结构。 */
final class ExifOrientation {

    /** 不旋转；没有方向、读不到或取值非法时都按它处理（api/system.md 4.4）。 */
    static final int NORMAL = 1;

    private static final short LITTLE_ENDIAN_MARK = 0x4949;
    private static final short BIG_ENDIAN_MARK = 0x4D4D;
    private static final short ORIENTATION_TAG = 0x0112;
    private static final short TYPE_SHORT = 3;

    private ExifOrientation() {}

    /** 方向在第一个目录（IFD0）中；内容不可信，结构损坏时返回 {@link #NORMAL}。 */
    static int read(byte[] tiffData) {
        ByteBuffer tiff = ByteBuffer.wrap(tiffData);
        try {
            short byteOrderMark = tiff.getShort(0);
            if (byteOrderMark == LITTLE_ENDIAN_MARK) {
                tiff.order(ByteOrder.LITTLE_ENDIAN);
            } else if (byteOrderMark != BIG_ENDIAN_MARK) {
                return NORMAL;
            }
            int directory = tiff.getInt(4);
            int entries = Short.toUnsignedInt(tiff.getShort(directory));
            for (int entry = directory + 2; entries > 0; entries--, entry += 12) {
                if (tiff.getShort(entry) == ORIENTATION_TAG) {
                    int value = tiff.getShort(entry + 2) == TYPE_SHORT ? tiff.getShort(entry + 8) : NORMAL;
                    return value >= 1 && value <= 8 ? value : NORMAL;
                }
            }
        } catch (IndexOutOfBoundsException malformed) {
            // 结构损坏：按没有方向处理
        }
        return NORMAL;
    }

    /** 只含方向的 26 字节 TIFF 结构（api/system.md 4.5 第 3、4 条规定的固定字节）。 */
    static byte[] toTiff(int orientation) {
        return ByteBuffer.allocate(26)
                .putShort(BIG_ENDIAN_MARK)
                .putShort((short) 42)
                .putInt(8)
                .putShort((short) 1)
                .putShort(ORIENTATION_TAG)
                .putShort(TYPE_SHORT)
                .putInt(1)
                .putShort((short) orientation)
                .array();
    }

    /** 方向 5～8 含 90° / 270° 旋转，显示时宽高互换。 */
    static boolean isTransposed(int orientation) {
        return orientation >= 5;
    }
}
