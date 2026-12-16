package com.inkstone.system.media;

import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.FileUploadRule;
import com.inkstone.system.domain.MediaInfo;
import com.twelvemonkeys.imageio.plugins.webp.WebPImageReaderSpi;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.awt.image.SampleModel;
import java.io.IOException;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.FileImageInputStream;
import javax.imageio.stream.ImageInputStream;

/**
 * 读取图片宽高，解码一次确认内容完好，并由解码结果生成两张缩略图（api/system.md 4.4）。
 *
 * <p>这里的像素上限与取样只控制正常大图的内存；畸形内容造成的长时间占用与堆溢出由子进程的时限与堆上限兜底，不逐个识别。
 */
final class ImageProcessor {

    /** 含 8192 × 6144 的手机 5000 万像素照片。 */
    private static final long MAX_PIXELS = 51_000_000;

    /** webp 解码器（TwelveMonkeys）不能边解边取样，占用约 20 字节 / 像素，上限另定。 */
    private static final long MAX_WEBP_PIXELS = 16_000_000;

    /** 取样的目标像素数。 */
    private static final long SAMPLED_PIXELS = 16_000_000;

    /** 取样后图像占用的堆上限。 */
    private static final long MAX_DECODED_BYTES = 128L * 1024 * 1024;

    private static final int LARGE_WIDTH = 800;
    private static final int SMALL_WIDTH = 400;

    private ImageProcessor() {}

    /**
     * @throws MediaRejectedException 无法解码、不接受的种类或尺寸过大
     * @throws IOException 缩略图生成失败
     */
    static ProcessedImage process(Path file, FileType type) throws IOException {
        Header header = readHeader(file, type);
        BufferedImage decoded = withReader(file, type, reader -> {
            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceSubsampling(header.step(), header.step(), 0, 0);
            return reader.read(0, param);
        });
        return new ProcessedImage(
                new MediaInfo(header.displayWidth(), header.displayHeight(), null),
                thumbnail(decoded, header, LARGE_WIDTH),
                thumbnail(decoded, header, SMALL_WIDTH));
    }

    private static byte[] thumbnail(BufferedImage decoded, Header header, int maxWidth) throws IOException {
        return ThumbnailRenderer.render(
                decoded, header.orientation(), header.displayWidth(), header.displayHeight(), maxWidth);
    }

    /** 打开图片执行 {@code action}；其中的任何失败都视为内容无法识别。 */
    private static <T> T withReader(Path file, FileType type, ReaderAction<T> action) {
        ImageReader reader = newReader(type);
        try (ImageInputStream input =
                type == FileType.WEBP ? new WebpInputStream(file) : new FileImageInputStream(file.toFile())) {
            reader.setInput(input, true, true);
            return action.apply(reader);
        } catch (MediaRejectedException e) {
            throw e;
        } catch (IOException | RuntimeException | AssertionError e) {
            // 解码器对畸形内容除 IOException 外还会抛数组越界等运行时异常，webp 解码器对未知模式抛 AssertionError
            throw MediaRejectedException.corrupted(e);
        } finally {
            reader.dispose();
        }
    }

    private static Header readHeader(Path file, FileType type) {
        return withReader(file, type, reader -> {
            // png / webp 不处理方向
            JpegHeader jpeg = type == FileType.JPEG ? JpegHeader.read(file) : null;
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            int orientation = jpeg == null ? 1 : jpeg.orientation();
            int displayWidth = JpegHeader.isTransposed(orientation) ? height : width;
            int displayHeight = JpegHeader.isTransposed(orientation) ? width : height;
            requireWithinLimits(displayWidth, displayHeight, type);
            if (jpeg != null && jpeg.components() == 4) {
                // CMYK / YCCK：JDK 能解码，但转为 RGB 后明显偏色
                throw new IOException("four-channel jpeg");
            }
            int step = 1;
            if (type == FileType.WEBP) {
                requireConsistentWebp(file, width, height);
            } else {
                step = samplingStep(width, height, displayWidth, bytesPerPixel(reader));
            }
            return new Header(displayWidth, displayHeight, orientation, step);
        });
    }

    /**
     * 隔行隔列取样的步长，1 为不取样。
     *
     * @param width 文件中存储的宽（未应用方向）
     * @param height 文件中存储的高
     * @param displayWidth 按显示方向的宽
     * @param bytesPerPixel 解码器输出的每像素字节数
     */
    static int samplingStep(int width, int height, int displayWidth, int bytesPerPixel) {
        int step = (int) Math.ceil(Math.sqrt((double) width * height / SAMPLED_PIXELS));
        // 取样后的显示宽度不低于大缩略图的宽度，否则长条图的缩略图会发虚
        step = Math.max(1, Math.min(step, displayWidth / LARGE_WIDTH));
        // 只有宽 800～1599 且很长的 16 位 png 会走到这里：宁可缩略图略虚，也不拒绝上传
        while ((long) Math.ceilDiv(width, step) * Math.ceilDiv(height, step) * bytesPerPixel > MAX_DECODED_BYTES) {
            step++;
        }
        return step;
    }

    /** 列出的第一种类型就是 {@code read} 采用的输出类型。 */
    private static int bytesPerPixel(ImageReader reader) throws IOException {
        SampleModel model = reader.getImageTypes(0).next().getSampleModel();
        return model.getNumDataElements() * DataBuffer.getDataTypeSize(model.getTransferType()) / Byte.SIZE;
    }

    /** 按识别出的格式取解码器，不让 ImageIO 按内容再猜一次；webp 直接实例化，不依赖 ImageIO 扫描插件时的类加载器。 */
    private static ImageReader newReader(FileType type) {
        return switch (type) {
            case JPEG -> ImageIO.getImageReadersByFormatName("jpeg").next();
            case PNG -> ImageIO.getImageReadersByFormatName("png").next();
            case WEBP -> new WebPImageReaderSpi().createReaderInstance(null);
            case MP4 -> throw new IllegalArgumentException("not an image type: " + type);
        };
    }

    private static void requireWithinLimits(int width, int height, FileType type) {
        long maxPixels = type == FileType.WEBP ? MAX_WEBP_PIXELS : MAX_PIXELS;
        long pixels = (long) width * height;
        int longSide = Math.max(width, height);
        if (longSide > FileUploadRule.MAX_IMAGE_SIDE_PX || pixels > maxPixels) {
            // 保持比例缩小时，长边不超过它就能通过
            double allowed =
                    Math.min(FileUploadRule.MAX_IMAGE_SIDE_PX, longSide * Math.sqrt((double) maxPixels / pixels));
            throw MediaRejectedException.tooLarge(width, height, (int) (allowed / 100) * 100);
        }
    }

    /**
     * 扩展格式（VP8X）的画布尺寸与内层有损帧的尺寸各写一份，解码器按后者分配内存：二者不一致时，很小的画布可以夹带一个超大的帧。规范要求静态
     * 图片的两者相等，这里据此检查；动图不接受。
     */
    private static void requireConsistentWebp(Path file, int width, int height) throws IOException {
        try (ImageInputStream in = new WebpInputStream(file)) {
            in.setByteOrder(ByteOrder.LITTLE_ENDIAN);
            in.seek(12);
            byte[] fourCc = new byte[4];
            while (in.getStreamPosition() + 8 <= in.length()) {
                in.readFully(fourCc);
                long length = in.readUnsignedInt();
                long start = in.getStreamPosition();
                String chunk = new String(fourCc, StandardCharsets.ISO_8859_1);
                if (chunk.equals("ANIM") || chunk.equals("ANMF")) {
                    throw new IOException("animated webp");
                }
                if (chunk.equals("VP8 ")) {
                    // 帧头：3 字节帧标记 + 3 字节起始码，然后是各 14 位的宽、高
                    in.seek(start + 6);
                    int frameWidth = in.readUnsignedShort() & 0x3FFF;
                    int frameHeight = in.readUnsignedShort() & 0x3FFF;
                    if (frameWidth != width || frameHeight != height) {
                        throw new IOException("webp frame size differs from canvas");
                    }
                }
                in.seek(start + length + (length & 1));
            }
        }
    }

    /**
     * 处理结果。
     *
     * @param media 按显示方向的宽高
     * @param largeThumbnail 800px 宽缩略图（JPEG）
     * @param smallThumbnail 400px 宽缩略图（JPEG）
     */
    record ProcessedImage(MediaInfo media, byte[] largeThumbnail, byte[] smallThumbnail) {}

    /** 按显示方向的宽高、EXIF 方向与取样步长。 */
    private record Header(int displayWidth, int displayHeight, int orientation, int step) {}

    @FunctionalInterface
    private interface ReaderAction<T> {
        T apply(ImageReader reader) throws IOException;
    }
}
