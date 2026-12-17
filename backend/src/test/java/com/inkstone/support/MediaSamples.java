package com.inkstone.support;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.awt.image.Raster;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.CRC32;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/** 上传测试用的图片与视频，全部由代码生成。 */
public final class MediaSamples {

    private MediaSamples() {}

    public static byte[] jpeg(int width, int height) {
        return encode(width, height, "jpeg");
    }

    public static byte[] png(int width, int height) {
        return encode(width, height, "png");
    }

    public static byte[] encode(BufferedImage image, String format) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, format, out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    /** 四通道 JPEG。 */
    public static byte[] cmykJpeg(int width, int height) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(output);
            writer.write(new IIOImage(
                    Raster.createInterleavedRaster(DataBuffer.TYPE_BYTE, width, height, 4, null), null, null));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }

    /** 渐进式 JPEG，JDK 编码器固定输出 10 个扫描段。 */
    public static byte[] progressiveJpeg(int width, int height) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        param.setProgressiveMode(ImageWriteParam.MODE_DEFAULT);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(picture(width, height), null, null), param);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }

    /** 在 JPEG 末尾（EOI 之前）追加 {@code count} 个只有段头、没有数据的扫描段；对渐进式是合法的直流细化，不改变图像。 */
    public static byte[] withExtraScans(byte[] jpeg, int count) {
        byte[] scan = {(byte) 0xFF, (byte) 0xDA, 0, 8, 1, 1, 0, 0, 0, 0x10};
        ByteBuffer scans = ByteBuffer.allocate(scan.length * count);
        for (int i = 0; i < count; i++) {
            scans.put(scan);
        }
        return concat(Arrays.copyOf(jpeg, jpeg.length - 2), scans.array(), new byte[] {(byte) 0xFF, (byte) 0xD9});
    }

    /** 在 JPEG 文件头之后插入只含方向标记的 EXIF 段；{@code orientation} 可以是非法值。 */
    public static byte[] withExifOrientation(byte[] jpeg, int orientation, ByteOrder order) {
        ByteBuffer tiff = ByteBuffer.allocate(26).order(order);
        tiff.put(ascii(order == ByteOrder.LITTLE_ENDIAN ? "II" : "MM"))
                .putShort((short) 42)
                .putInt(8)
                .putShort((short) 1)
                .putShort((short) 0x0112)
                .putShort((short) 3)
                .putInt(1)
                .putShort((short) orientation);
        return withApp1(jpeg, concat(ascii("Exif\0\0"), tiff.array()));
    }

    /** 在 JPEG 文件头之后插入一个 APP1 段。 */
    public static byte[] withApp1(byte[] jpeg, byte[] payload) {
        return concat(
                Arrays.copyOf(jpeg, 2),
                new byte[] {(byte) 0xFF, (byte) 0xE1},
                ByteBuffer.allocate(2).putShort((short) (payload.length + 2)).array(),
                payload,
                Arrays.copyOfRange(jpeg, 2, jpeg.length));
    }

    /** 只有文件头与空数据块的 8 位 RGB PNG：声明任意尺寸，没有像素数据。 */
    public static byte[] pngHeaderOnly(int width, int height) {
        return pngHeaderOnly(width, height, 8, 2);
    }

    /** @param colorType 2 为 RGB，6 为 RGBA */
    public static byte[] pngHeaderOnly(int width, int height, int bitDepth, int colorType) {
        byte[] ihdr = ByteBuffer.allocate(13)
                .putInt(width)
                .putInt(height)
                .put(new byte[] {(byte) bitDepth, (byte) colorType, 0, 0, 0})
                .array();
        return concat(
                new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'},
                pngChunk("IHDR", ihdr),
                pngChunk("IDAT", new byte[0]),
                pngChunk("IEND", new byte[0]));
    }

    public static byte[] pngChunk(String type, byte[] data) {
        CRC32 crc = new CRC32();
        crc.update(ascii(type));
        crc.update(data);
        return concat(
                ByteBuffer.allocate(4).putInt(data.length).array(),
                ascii(type),
                data,
                ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
    }

    /** 单色无损 webp：各颜色通道的编码表只有一个符号，像素不占数据位，因此任意尺寸都只有几十字节。 */
    public static byte[] webp(int width, int height) {
        return riff(losslessImage(width, height));
    }

    private static byte[] losslessImage(int width, int height) {
        long bits = 0x2FL | (long) (width - 1) << 8 | (long) (height - 1) << 22;
        // 之后依次为：alpha 1 位、版本 3 位、变换 / 颜色缓存 / 元编码各 1 位（均为 0），共 43 位；再是 5 个单符号编码表，每个 4 位：
        // 简单编码 = 1、符号数 - 1 = 0、符号长 8 位 = 0、符号 = 0
        for (int table = 0; table < 5; table++) {
            bits |= 1L << (43 + table * 4);
        }
        // 末尾多留 8 字节：TwelveMonkeys 按 8 字节预读
        byte[] data = ByteBuffer.allocate(16)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putLong(bits)
                .array();
        return chunk("VP8L", data);
    }

    /** 扩展格式 webp：同一幅图重复 {@code count} 次（规范只允许一次），解码器会逐个完整解码，很小的文件就能占用很久。 */
    public static byte[] webpWithRepeatedImage(int width, int height, int count) {
        byte[][] images = new byte[count][];
        Arrays.fill(images, losslessImage(width, height));
        return riff(concat(canvas(width, height), concat(images)));
    }

    /** 动图 webp：只有画布与动画参数块，没有帧。 */
    public static byte[] animatedWebp() {
        byte[] canvas = new byte[10];
        canvas[0] = 0x02;
        return riff(concat(chunk("VP8X", canvas), chunk("ANIM", new byte[6]), chunk("ANMF", new byte[16])));
    }

    /** 扩展格式 webp：画布尺寸之外，内层有损帧自带另一组尺寸（没有帧数据）。 */
    public static byte[] webpWithInnerFrame(int canvasWidth, int canvasHeight, int frameWidth, int frameHeight) {
        ByteBuffer frame = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN);
        frame.put(new byte[] {0x10, 0, 0, (byte) 0x9D, 0x01, 0x2A})
                .putShort((short) frameWidth)
                .putShort((short) frameHeight);
        return riff(concat(canvas(canvasWidth, canvasHeight), chunk("VP8 ", frame.array())));
    }

    private static byte[] canvas(int width, int height) {
        ByteBuffer canvas = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN);
        canvas.putInt(0).putInt(width - 1).position(7);
        canvas.putInt(height - 1);
        return chunk("VP8X", Arrays.copyOf(canvas.array(), 10));
    }

    /** 只有一条轨的 mp4：头部盒齐全，mdat 为占位数据。 */
    public static byte[] mp4(String brand, String handler, int width, int height, long durationMillis) {
        ByteBuffer mvhd = ByteBuffer.allocate(100);
        mvhd.position(12);
        mvhd.putInt(1000).putInt((int) durationMillis).putInt(0x00010000);
        return concat(
                box("ftyp", concat(ascii(brand), new byte[4], ascii("isom"))),
                box("mdat", new byte[1024]),
                box("moov", concat(box("mvhd", mvhd.array()), track(handler, width, height, durationMillis))));
    }

    public static byte[] mp4(int width, int height, long durationMillis) {
        return mp4("isom", "vide", width, height, durationMillis);
    }

    private static byte[] track(String handler, int width, int height, long durationMillis) {
        ByteBuffer tkhd = ByteBuffer.allocate(84);
        tkhd.position(12);
        tkhd.putInt(1).putInt(0).putInt((int) durationMillis);
        tkhd.putInt(76, width << 16).putInt(80, height << 16);
        ByteBuffer mdhd = ByteBuffer.allocate(24);
        mdhd.position(12);
        mdhd.putInt(1000).putInt((int) durationMillis).putShort((short) 0x55C4);
        byte[] hdlr = concat(new byte[8], ascii(handler), new byte[13]);
        return box(
                "trak",
                concat(box("tkhd", tkhd.array()), box("mdia", concat(box("mdhd", mdhd.array()), box("hdlr", hdlr)))));
    }

    public static byte[] box(String type, byte[] content) {
        return concat(ByteBuffer.allocate(4).putInt(content.length + 8).array(), ascii(type), content);
    }

    public static byte[] concat(byte[]... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts) {
            out.writeBytes(part);
        }
        return out.toByteArray();
    }

    public static byte[] riff(byte[] chunks) {
        return concat(ascii("RIFF"), littleEndian(chunks.length + 4), ascii("WEBP"), chunks);
    }

    public static byte[] chunk(String fourCc, byte[] data) {
        return concat(ascii(fourCc), littleEndian(data.length), data, new byte[data.length % 2]);
    }

    private static byte[] littleEndian(int value) {
        return ByteBuffer.allocate(4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putInt(value)
                .array();
    }

    public static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] encode(int width, int height, String format) {
        return encode(picture(width, height), format);
    }

    private static BufferedImage picture(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.ORANGE);
        graphics.fillOval(0, 0, width, height);
        graphics.dispose();
        return image;
    }
}
