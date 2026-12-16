package com.inkstone.system.service;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaInfo;
import com.twelvemonkeys.imageio.plugins.webp.WebPImageReaderSpi;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.awt.image.SampleModel;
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
 * <p>防解压炸弹：解码前先检查文件头，边长、像素数或扫描段数超限即拒绝；解码时按 {@link DecodePlan} 隔行隔列取样；同时进行的解码数受
 * {@link #decodePermits} 限制（请求在虚拟线程上执行，没有线程池上限）。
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

    /** 每个扫描段都要处理整幅图，段数不限时几 MB 的文件就能占用解码名额数小时；常见渐进式约 10 段。 */
    private static final int MAX_SCANS = 32;

    private static final DecodePlan WEBP_PLAN = new DecodePlan(1, true);

    private static final int LARGE_WIDTH = 800;
    private static final int SMALL_WIDTH = 400;

    private static final int DECODE_PERMITS = 2;

    /** 等待名额的请求数上限（近似）：每个等待者占着两份临时文件。 */
    static final int MAX_WAITING = 20;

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
     * @throws BizException 26008、26009；等待解码名额的请求过多或等待超时 26501
     */
    ProcessedImage process(Path file, FileType type) throws IOException {
        if (type == FileType.WEBP) {
            // 连读文件头都要把整个文件放进内存，因此先取名额，等待中的请求不占堆
            return withPermits(DECODE_PERMITS, () -> decode(file, type, readHeader(file, type)));
        }
        Header header = readHeader(file, type);
        return withPermits(header.plan().isExclusive() ? DECODE_PERMITS : 1, () -> decode(file, type, header));
    }

    private static ProcessedImage decode(Path file, FileType type, Header header) throws IOException {
        BufferedImage decoded = withReader(file, type, reader -> {
            int step = header.plan().step();
            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceSubsampling(step, step, 0, 0);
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

    private ProcessedImage withPermits(int permits, DecodeAction action) throws IOException {
        acquire(permits);
        try {
            return action.run();
        } finally {
            decodePermits.release(permits);
        }
    }

    private void acquire(int permits) {
        if (decodePermits.getQueueLength() >= MAX_WAITING) {
            log.warn("image decoding rejected: {} requests already waiting", MAX_WAITING);
            throw BizException.of(ErrorCode.FILE_UPLOAD_FAILED);
        }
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

    private static Header readHeader(Path file, FileType type) {
        return withReader(file, type, reader -> {
            // 须先于解码器读取 JPEG，见 JpegHeader；png / webp 不处理方向
            JpegHeader jpeg = type == FileType.JPEG ? JpegHeader.read(file) : null;
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            int orientation = jpeg == null ? 1 : jpeg.orientation();
            int displayWidth = JpegHeader.isTransposed(orientation) ? height : width;
            int displayHeight = JpegHeader.isTransposed(orientation) ? width : height;
            requireWithinLimits(displayWidth, displayHeight, type);
            if (jpeg != null) {
                requireDecodable(jpeg);
            }
            DecodePlan plan;
            if (type == FileType.WEBP) {
                requireConsistentWebp(file, width, height);
                plan = WEBP_PLAN;
            } else {
                plan = DecodePlan.of(width, height, displayWidth, bytesPerPixel(reader));
            }
            return new Header(displayWidth, displayHeight, orientation, plan);
        });
    }

    private static void requireDecodable(JpegHeader jpeg) throws IOException {
        if (jpeg.components() == 4) {
            // CMYK / YCCK：JDK 能解码，但转为 RGB 后明显偏色
            throw new IOException("four-channel jpeg");
        }
        if (jpeg.scans() > MAX_SCANS) {
            throw new IOException("too many jpeg scans: " + jpeg.scans());
        }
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
        if (longSide > MAX_SIDE || pixels > maxPixels) {
            // 保持比例缩小时，长边不超过它就能通过
            double allowed = Math.min(MAX_SIDE, longSide * Math.sqrt((double) maxPixels / pixels));
            throw BizException.of(ErrorCode.FILE_IMAGE_TOO_LARGE)
                    .with("suggested_side_px", (int) (allowed / 100) * 100)
                    .with("width", width)
                    .with("height", height);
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

    /** 按显示方向的宽高、EXIF 方向与解码方式。 */
    private record Header(int displayWidth, int displayHeight, int orientation, DecodePlan plan) {}

    @FunctionalInterface
    private interface ReaderAction<T> {
        T apply(ImageReader reader) throws IOException;
    }

    @FunctionalInterface
    private interface DecodeAction {
        ProcessedImage run() throws IOException;
    }
}
