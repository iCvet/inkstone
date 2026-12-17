package com.inkstone.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** 逐像素比较（REQ-008-AC7、AC8）：解码后不做颜色转换，每个通道的值必须完全相同。 */
public final class ImagePixels {

    private ImagePixels() {}

    public static void assertSame(byte[] actual, byte[] expected) throws IOException {
        BufferedImage actualImage = ImageIO.read(new ByteArrayInputStream(actual));
        BufferedImage expectedImage = ImageIO.read(new ByteArrayInputStream(expected));
        // 含通道数、位深与色彩空间
        assertThat(actualImage.getColorModel()).isEqualTo(expectedImage.getColorModel());
        assertThat(actualImage.getRaster().getBounds())
                .isEqualTo(expectedImage.getRaster().getBounds());
        assertThat(Arrays.equals(samples(actualImage), samples(expectedImage)))
                .as("same pixels")
                .isTrue();
    }

    private static int[] samples(BufferedImage image) {
        Raster raster = image.getRaster();
        return raster.getPixels(0, 0, raster.getWidth(), raster.getHeight(), (int[]) null);
    }
}
