package com.inkstone.system.service;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaInfo;
import com.twelvemonkeys.imageio.plugins.webp.WebPImageReaderSpi;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.FileImageInputStream;
import javax.imageio.stream.ImageInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 读取图片宽高，解码一次确认内容完好，并由解码结果生成两张缩略图（api/system.md 4.4）。无法解码 → 26008，尺寸超过解码上限 → 26009。
 *
 * <p>防解压炸弹：解码前只读文件头，边长或像素数超限即拒绝；解码时隔行隔列取样；同时进行的解码数受 {@link #decodePermits} 限制（请求在虚拟
 * 线程上执行，没有线程池上限）。
 */
@Component
class ImageProcessor {

    private static final Logger log = LoggerFactory.getLogger(ImageProcessor.class);

    /** 含 8192 × 6144 的手机 5000 万像素照片。 */
    static final long MAX_PIXELS = 51_000_000;

    /** webp 解码器（TwelveMonkeys）不能边解边取样，占用约 20 字节 / 像素，上限另定。 */
    static final long MAX_WEBP_PIXELS = 16_000_000;

    /** 解码按行缓冲，边长决定行缓冲大小。 */
    static final int MAX_SIDE = 20_000;

    /** 长边不超过它就一定不超限，用于 26009 的提示。 */
    private static final int SUGGESTED_SIDE = 7000;

    private static final int SUGGESTED_WEBP_SIDE = 4000;

    /** 像素数超过它的 jpg / png 与 webp 一样独占解码：渐进式 JPEG 的系数缓存在堆外，两张同时解码可能越过容器内存上限。 */
    private static final long EXCLUSIVE_PIXELS = 16_000_000;

    /** 取样的目标像素数；为保证缩略图清晰，可能超过它（见 {@link #sampling}）。 */
    private static final long SAMPLED_PIXELS = 4_000_000;

    private static final int LARGE_WIDTH = 800;
    private static final int SMALL_WIDTH = 400;

    private static final int DECODE_PERMITS = 2;

    /** 公平：独占全部名额的请求不会被后到的小图一直插队。 */
    final Semaphore decodePermits = new Semaphore(DECODE_PERMITS, true);

    private final Duration maxWait;

    ImageProcessor() {
        this(Duration.ofSeconds(30));
    }

    /** @param maxWait 等待解码名额的最长时间 */
    ImageProcessor(Duration maxWait) {
        this.maxWait = maxWait;
    }

    /**
     * @throws IOException 缩略图生成失败
     * @throws BizException 26008、26009；等待解码名额超时 26501
     */
    ProcessedImage process(Path file, FileType type) throws IOException {
        Header header = withReader(file, type, reader -> readHeader(reader, file, type));
        int permits = type == FileType.WEBP || header.pixels() > EXCLUSIVE_PIXELS ? DECODE_PERMITS : 1;
        acquire(permits);
        try {
            BufferedImage decoded = withReader(file, type, reader -> reader.read(0, sampled(reader, header)));
            return new ProcessedImage(
                    new MediaInfo(header.displayWidth(), header.displayHeight(), null),
                    thumbnail(decoded, header, LARGE_WIDTH),
                    thumbnail(decoded, header, SMALL_WIDTH));
        } finally {
            decodePermits.release(permits);
        }
    }

    private static byte[] thumbnail(BufferedImage decoded, Header header, int maxWidth) throws IOException {
        return ThumbnailRenderer.render(
                decoded, header.orientation(), header.displayWidth(), header.displayHeight(), maxWidth);
    }

    private void acquire(int permits) {
        boolean isAcquired = false;
        try {
            isAcquired = decodePermits.tryAcquire(permits, maxWait.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (!isAcquired) {
            log.warn("image decoding rejected: no permit within {}", maxWait);
            throw BizException.of(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    /** 打开图片执行 {@code action}；其中的任何失败都视为内容无法识别。 */
    private static <T> T withReader(Path file, FileType type, ReaderAction<T> action) {
        ImageReader reader = newReader(type);
        try (ImageInputStream input =
                type == FileType.WEBP ? new WebpInputStream(file) : new FileImageInputStream(file.toFile())) {
            reader.setInput(input, true, true);
            return action.apply(reader);
        } catch (BizException e) {
            throw e;
        } catch (IOException | RuntimeException | AssertionError e) {
            // 解码器对畸形内容除 IOException 外还会抛数组越界等运行时异常，webp 解码器对未知模式抛 AssertionError
            log.debug("image not decodable: {}", type, e);
            throw BizException.of(ErrorCode.FILE_CORRUPTED);
        } finally {
            reader.dispose();
        }
    }

    private static Header readHeader(ImageReader reader, Path file, FileType type) throws IOException {
        // png / webp 不处理方向
        JpegHeader jpeg = type == FileType.JPEG ? JpegHeader.read(file) : null;
        Header header = new Header(reader.getWidth(0), reader.getHeight(0), jpeg == null ? 1 : jpeg.orientation());
        requireWithinLimits(header, type);
        if (jpeg != null && jpeg.components() == 4) {
            // CMYK / YCCK：JDK 能解码，但转为 RGB 后明显偏色
            throw new IOException("four-channel jpeg");
        }
        if (type == FileType.WEBP) {
            requireConsistentWebp(file, header.width(), header.height());
        }
        return header;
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

    private static void requireWithinLimits(Header header, FileType type) {
        boolean isWebp = type == FileType.WEBP;
        if (Math.max(header.width(), header.height()) > MAX_SIDE
                || header.pixels() > (isWebp ? MAX_WEBP_PIXELS : MAX_PIXELS)) {
            throw BizException.of(ErrorCode.FILE_IMAGE_TOO_LARGE)
                    .with("suggested_side_px", isWebp ? SUGGESTED_WEBP_SIDE : SUGGESTED_SIDE)
                    .with("width", header.displayWidth())
                    .with("height", header.displayHeight());
        }
    }

    private static ImageReadParam sampled(ImageReader reader, Header header) {
        int step = sampling(header);
        ImageReadParam param = reader.getDefaultReadParam();
        param.setSourceSubsampling(step, step, 0, 0);
        return param;
    }

    /** 取样步长：取到约 {@link #SAMPLED_PIXELS}，但取样后的显示宽度不低于大缩略图的宽度，否则长条图的缩略图会发虚。 */
    private static int sampling(Header header) {
        int step = (int) Math.ceil(Math.sqrt((double) header.pixels() / SAMPLED_PIXELS));
        return Math.max(1, Math.min(step, header.displayWidth() / LARGE_WIDTH));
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

    /** 文件中存储的宽高（未应用方向）与方向。 */
    private record Header(int width, int height, int orientation) {

        long pixels() {
            return (long) width * height;
        }

        int displayWidth() {
            return JpegHeader.isTransposed(orientation) ? height : width;
        }

        int displayHeight() {
            return JpegHeader.isTransposed(orientation) ? width : height;
        }
    }

    @FunctionalInterface
    private interface ReaderAction<T> {
        T apply(ImageReader reader) throws IOException;
    }
}
