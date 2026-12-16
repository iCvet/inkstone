package com.inkstone.system.service;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaInfo;
import com.twelvemonkeys.imageio.plugins.webp.WebPImageReaderSpi;
import java.io.IOException;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.Semaphore;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.FileImageInputStream;
import javax.imageio.stream.ImageInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 读取图片宽高，并实际解码一次确认内容完好；无法解码 → 26008。
 *
 * <p>防解压炸弹：解码前只读文件头，边长或像素数超限即拒绝；解码时隔行隔列取样，结果不超过 {@link #MAX_DECODED_PIXELS}；同时进行的
 * 解码数受 {@link #decodePermits} 限制（请求在虚拟线程上执行，没有线程池上限）。
 */
@Component
class ImageInspector {

    private static final Logger log = LoggerFactory.getLogger(ImageInspector.class);

    /** 手机 4800 万像素照片（8064 × 6048）可以上传。 */
    static final long MAX_PIXELS = 50_000_000;

    /** webp 解码器（TwelveMonkeys）不能边解边取样，占用约 20 字节 / 像素，上限另定：1600 万像素约占 330MB 堆。 */
    static final long MAX_WEBP_PIXELS = 16_000_000;

    /** 解码按行缓冲，边长决定行缓冲大小。 */
    static final int MAX_SIDE = 20_000;

    private static final long MAX_DECODED_PIXELS = 4_000_000;

    private static final int DECODE_PERMITS = 2;

    private final Semaphore decodePermits = new Semaphore(DECODE_PERMITS);

    MediaInfo inspect(Path file, FileType type) {
        // webp 内存占用大，独占全部许可
        int permits = type == FileType.WEBP ? DECODE_PERMITS : 1;
        ImageReader reader = newReader(type);
        try (ImageInputStream input = new FileImageInputStream(file.toFile())) {
            reader.setInput(input, true, true);
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            requireDecodable(width, height, type);
            if (type == FileType.WEBP) {
                requireConsistentWebp(file, width, height);
            }
            decodePermits.acquireUninterruptibly(permits);
            try {
                reader.read(0, sampled(reader, width, height));
            } finally {
                decodePermits.release(permits);
            }
            return new MediaInfo(width, height, null);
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

    /** 按识别出的格式取解码器，不让 ImageIO 按内容再猜一次；webp 直接实例化，不依赖 ImageIO 扫描插件时的类加载器。 */
    private static ImageReader newReader(FileType type) {
        return switch (type) {
            case JPEG -> ImageIO.getImageReadersByFormatName("jpeg").next();
            case PNG -> ImageIO.getImageReadersByFormatName("png").next();
            case WEBP -> new WebPImageReaderSpi().createReaderInstance(null);
            case MP4 -> throw new IllegalArgumentException("not an image type: " + type);
        };
    }

    private static void requireDecodable(int width, int height, FileType type) throws IOException {
        long maxPixels = type == FileType.WEBP ? MAX_WEBP_PIXELS : MAX_PIXELS;
        if (width > MAX_SIDE || height > MAX_SIDE || (long) width * height > maxPixels) {
            throw new IOException("image too large to decode: " + width + "x" + height);
        }
    }

    private static ImageReadParam sampled(ImageReader reader, int width, int height) {
        int step = (int) Math.ceil(Math.sqrt((double) width * height / MAX_DECODED_PIXELS));
        ImageReadParam param = reader.getDefaultReadParam();
        param.setSourceSubsampling(step, step, 0, 0);
        return param;
    }

    /**
     * 扩展格式（VP8X）的画布尺寸与内层有损帧的尺寸各写一份，解码器按后者分配内存：二者不一致时，很小的画布可以夹带一个超大的帧。规范要求静态
     * 图片的两者相等，这里据此检查；动图不接受。
     */
    private static void requireConsistentWebp(Path file, int width, int height) throws IOException {
        try (ImageInputStream in = new FileImageInputStream(file.toFile())) {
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
}
