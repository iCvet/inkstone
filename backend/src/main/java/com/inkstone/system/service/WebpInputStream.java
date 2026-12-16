package com.inkstone.system.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.stream.ImageInputStreamImpl;

/**
 * 供 TwelveMonkeys webp 解码器使用的内存输入流（文件不超过 10MB，且同时只解码一张）。
 *
 * <p>该解码器逐字节移动文件指针，直接读文件时每个字节都有数次系统调用；并且数据提前结束时不报错，而是对余下的每个像素各抛一次、吞一次
 * {@link java.io.EOFException}，几十字节的文件就能占用解码器数分钟。因此：内容读入内存；末尾补 {@link #PADDING} 个 0，容纳正常的预读；
 * 再往后读抛出不会被吞掉的普通 {@link IOException}，立即结束解码。
 */
final class WebpInputStream extends ImageInputStreamImpl {

    /** 解码器每次预读 8 字节。 */
    private static final int PADDING = 32;

    private final byte[] data;

    WebpInputStream(Path file) throws IOException {
        byte[] content = Files.readAllBytes(file);
        this.data = Arrays.copyOf(content, content.length + PADDING);
    }

    @Override
    public int read() throws IOException {
        requireAvailable();
        bitOffset = 0;
        return Byte.toUnsignedInt(data[(int) streamPos++]);
    }

    @Override
    public int read(byte[] target, int offset, int length) throws IOException {
        requireAvailable();
        bitOffset = 0;
        int count = (int) Math.min(length, data.length - streamPos);
        System.arraycopy(data, (int) streamPos, target, offset, count);
        streamPos += count;
        return count;
    }

    @Override
    public long length() {
        return data.length - PADDING;
    }

    private void requireAvailable() throws IOException {
        if (streamPos >= data.length) {
            throw new IOException("webp data truncated");
        }
    }
}
