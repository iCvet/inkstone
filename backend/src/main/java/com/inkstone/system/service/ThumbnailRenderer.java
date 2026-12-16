package com.inkstone.system.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import net.coobird.thumbnailator.Thumbnails;
import net.coobird.thumbnailator.util.exif.ExifFilterUtils;
import net.coobird.thumbnailator.util.exif.Orientation;

/** 由已解码的图像生成 JPEG 缩略图（api/system.md 4.4）：按显示方向输出、不放大、透明部分铺白，不带任何元数据。 */
final class ThumbnailRenderer {

    private static final double QUALITY = 0.82;

    private ThumbnailRenderer() {}

    /**
     * @param decoded 解码结果，可以是取样后的；方向尚未应用
     * @param orientation EXIF 方向 1～8
     * @param displayWidth 原图按显示方向的宽
     * @param displayHeight 原图按显示方向的高
     * @param maxWidth 缩略图宽度上限，原图更窄时按原宽输出
     */
    static byte[] render(BufferedImage decoded, int orientation, int displayWidth, int displayHeight, int maxWidth)
            throws IOException {
        int width = Math.min(maxWidth, displayWidth);
        int height = Math.max(1, (int) Math.round((double) displayHeight * width / displayWidth));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            // 先缩小再旋转，旋转只处理小图；尺寸按显示方向给出，方向过滤器含宽高互换时 Thumbnailator 会自行换算缩小的目标
            Thumbnails.of(decoded)
                    .forceSize(width, height)
                    .imageType(BufferedImage.TYPE_INT_ARGB)
                    .addFilter(ThumbnailRenderer::flatten)
                    .addFilter(ExifFilterUtils.getFilterForOrientation(Orientation.typeOf(orientation)))
                    .outputFormat("jpg")
                    .outputQuality(QUALITY)
                    .toOutputStream(out);
        } catch (RuntimeException e) {
            throw new IOException("thumbnail rendering failed", e);
        }
        return out.toByteArray();
    }

    /** 转为不透明的 sRGB 三通道，透明部分为白色。 */
    private static BufferedImage flatten(BufferedImage image) {
        BufferedImage opaque = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = opaque.createGraphics();
        graphics.drawImage(image, 0, 0, Color.WHITE, null);
        graphics.dispose();
        return opaque;
    }
}
