package com.inkstone.system.media;

import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * mp4 的随机读写，按块缓存。盒头、字段与清零都是分散的几个字节，逐次调用文件通道太慢（大量小盒的文件有上千万个盒）；读写共用同一块缓存，读到的总是
 * 已改写的内容。不用内存映射：Windows 上映射未释放前文件不能改名。
 */
final class Mp4File {

    private static final int BLOCK_BYTES = 64 * 1024;

    private final FileChannel channel;
    private final long size;
    private final ByteBuffer block = ByteBuffer.allocate(BLOCK_BYTES).limit(0);
    private final ByteBuffer zeros = ByteBuffer.allocate(BLOCK_BYTES);
    private long blockStart;
    private boolean isDirty;

    Mp4File(FileChannel channel) throws IOException {
        this.channel = channel;
        this.size = channel.size();
    }

    long size() {
        return size;
    }

    int u8(long position) throws IOException {
        load(position);
        return Byte.toUnsignedInt(block.get((int) (position - blockStart)));
    }

    int u16(long position) throws IOException {
        return u8(position) << 8 | u8(position + 1);
    }

    long u32(long position) throws IOException {
        return (long) u16(position) << 16 | u16(position + 2);
    }

    /** 有符号：最高位为 1 的长度或偏移由调用方当作越界处理。 */
    long s64(long position) throws IOException {
        return u32(position) << 32 | u32(position + 4);
    }

    String fourCc(long position) throws IOException {
        byte[] code = {(byte) u8(position), (byte) u8(position + 1), (byte) u8(position + 2), (byte) u8(position + 3)};
        return new String(code, StandardCharsets.ISO_8859_1);
    }

    void write(long position, byte[] data) throws IOException {
        for (int i = 0; i < data.length; i++) {
            load(position + i);
            block.put((int) (position + i - blockStart), data[i]);
            isDirty = true;
        }
    }

    /** 把 [from, to) 写为 0；整块的直接写，不先读入。 */
    void zero(long from, long to) throws IOException {
        long position = from;
        while (position < to) {
            boolean isWholeBlock = position % BLOCK_BYTES == 0 && to - position >= BLOCK_BYTES;
            if (isWholeBlock && !isCached(position)) {
                writeFully(zeros.clear(), position);
                position += BLOCK_BYTES;
                continue;
            }
            load(position);
            int start = (int) (position - blockStart);
            int end = (int) Math.min(to - blockStart, block.limit());
            Arrays.fill(block.array(), start, end, (byte) 0);
            isDirty = true;
            position = blockStart + end;
        }
    }

    void flush() throws IOException {
        if (isDirty) {
            writeFully(block.duplicate().position(0), blockStart);
            isDirty = false;
        }
    }

    private boolean isCached(long position) {
        return position >= blockStart && position < blockStart + block.limit();
    }

    private void load(long position) throws IOException {
        if (isCached(position)) {
            return;
        }
        if (position < 0 || position >= size) {
            // 调用方已按盒长与文件长度校验，不应到达
            throw new EOFException("position " + position);
        }
        flush();
        blockStart = position - position % BLOCK_BYTES;
        block.clear().limit((int) Math.min(BLOCK_BYTES, size - blockStart));
        while (block.hasRemaining()) {
            if (channel.read(block, blockStart + block.position()) < 0) {
                throw new EOFException();
            }
        }
        block.flip();
    }

    private void writeFully(ByteBuffer data, long position) throws IOException {
        for (long at = position; data.hasRemaining(); ) {
            at += channel.write(data, at);
        }
    }
}
