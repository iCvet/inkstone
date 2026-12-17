package com.inkstone.system.media;

import com.inkstone.system.domain.FileType;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 图片去除隐私信息（api/system.md 4.5，NFR-021）：按白名单把显示所需的段 / 块复制到新文件，其余不看内容一律去除；图像压缩数据逐字节照抄，
 * 不解码重编。唯一读取的元数据是方向。
 *
 * <p>只判断结构：段 / 块的内容是否合法由随后对改写结果的解码判定。
 */
final class ImageSanitizer {

    private static final int COPY_BUFFER_BYTES = 8 * 1024;

    private ImageSanitizer() {}

    /**
     * @return 改写后的文件中的方向，1～8
     * @throws MediaRejectedException 截断或结构损坏
     * @throws IOException 读写文件本身失败
     */
    static int sanitize(Path source, Path target, FileType type) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(source)));
                OutputStream out = new BufferedOutputStream(Files.newOutputStream(target))) {
            return switch (type) {
                case JPEG -> new JpegSanitizer(in, out).sanitize();
                case PNG -> PngSanitizer.sanitize(in, out);
                case WEBP -> {
                    WebpSanitizer.sanitize(in, out);
                    // 浏览器忽略 webp 的 EXIF 方向，去除后显示不变
                    yield ExifOrientation.NORMAL;
                }
                case MP4 -> throw new IllegalArgumentException("not an image type: " + type);
            };
        } catch (EOFException truncated) {
            throw MediaRejectedException.corrupted(truncated);
        }
    }

    /** @throws EOFException 不足 {@code count} 字节 */
    static void copy(InputStream in, OutputStream out, long count) throws IOException {
        byte[] buffer = new byte[(int) Math.min(count, COPY_BUFFER_BYTES)];
        for (long remaining = count; remaining > 0; ) {
            int read = in.read(buffer, 0, (int) Math.min(remaining, buffer.length));
            if (read < 0) {
                throw new EOFException();
            }
            out.write(buffer, 0, read);
            remaining -= read;
        }
    }
}
