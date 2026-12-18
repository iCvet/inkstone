package com.inkstone.system.media;

import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Arrays;
import java.util.List;

/**
 * 音视频样本在文件中占用的区间（api/system.md 4.5 第 6 条 (d)）：按保留轨道的采样表逐块计算，合并重叠与相邻的区间，按位置排序。
 *
 * <p>输入不可信：表项数已按盒长校验，长度与偏移用 64 位整数并检查溢出；采样表按顺序流式读取，耗时与表长成正比。区间以 int 保存（文件不超过 2GB，
 * 由调用方保证），每个块 8 字节，最多约为文件长度的两倍。
 */
final class Mp4SampleRanges {

    private static final int MAX_BUFFER_BYTES = 64 * 1024;

    private final int[] starts;
    private final int[] ends;
    private int count;

    private Mp4SampleRanges(int capacity) {
        starts = new int[capacity];
        ends = new int[capacity];
    }

    /**
     * @param fileSize 不超过 {@link Integer#MAX_VALUE}
     * @throws MediaRejectedException 采样表不可信
     */
    static Mp4SampleRanges of(FileChannel channel, long fileSize, List<Mp4Track> tracks) throws IOException {
        long capacity = 0;
        for (Mp4Track track : tracks) {
            capacity += track.chunkCount;
        }
        // 每个块偏移至少占 4 字节，不会超过文件长度的四分之一
        Mp4SampleRanges ranges = new Mp4SampleRanges(Math.toIntExact(capacity));
        try {
            for (Mp4Track track : tracks) {
                ranges.addChunks(channel, fileSize, track);
            }
        } catch (ArithmeticException e) {
            throw MediaRejectedException.corrupted(e);
        }
        ranges.merge();
        return ranges;
    }

    int count() {
        return count;
    }

    long start(int index) {
        return starts[index];
    }

    long end(int index) {
        return ends[index];
    }

    /** 每个块的长度 = 块内各样本大小之和，从块偏移起连续存放。 */
    private void addChunks(FileChannel channel, long fileSize, Mp4Track track) throws IOException {
        if (track.chunkCount == 0 || track.sampleCount == 0) {
            return;
        }
        Mp4Sanitizer.require(track.samplesPerChunkEntries > 0, "chunks without stsc entries");
        // 个别 PCM 文件把样本大小写成 1，按表计算会漏算并清掉真实的声音
        Mp4Sanitizer.require(
                !track.isAudio || track.sampleSize == 0 || track.sampleSize * 8 >= track.maxFrameBits,
                "audio sample size too small");
        SamplesPerChunk perChunk =
                new SamplesPerChunk(table(channel, track.samplesPerChunkAt, track.samplesPerChunkEntries * 12));
        Table sizes = track.sampleSize == 0 ? table(channel, track.sampleSizesAt, track.sampleCount * 4) : null;
        Table offsets = table(channel, track.chunkOffsetsAt, track.chunkCount * (track.hasLargeOffsets ? 8 : 4));
        long remaining = track.sampleCount;
        for (long chunk = 1; chunk <= track.chunkCount && remaining > 0; chunk++) {
            // 块内样本数超过样本总数时只计到总数为止，播放器同样处理
            long samples = Math.min(perChunk.of(chunk), remaining);
            remaining -= samples;
            long length = sizes == null ? Math.multiplyExact(samples, track.sampleSize) : sizes.sum(samples);
            long offset = track.hasLargeOffsets ? offsets.s64() : offsets.u32();
            if (length > 0) {
                add(offset, Math.addExact(offset, length), fileSize);
            }
        }
        perChunk.verifyRest();
    }

    private void add(long start, long end, long fileSize) {
        Mp4Sanitizer.require(start >= 0 && end <= fileSize, "chunk outside file");
        starts[count] = (int) start;
        ends[count] = (int) end;
        count++;
    }

    /**
     * 区间的并集：起点与终点分别排序后扫描，某点被覆盖的次数 = 不大于它的起点数 − 不大于它的终点数。结果写回数组前部，第 m 个结果写入时，前 m + 1
     * 个起点与前 m 个终点都已读过。
     */
    private void merge() {
        Arrays.sort(starts, 0, count);
        Arrays.sort(ends, 0, count);
        int merged = 0;
        int nextStart = 0;
        int nextEnd = 0;
        int open = 0;
        int mergedStart = 0;
        while (nextEnd < count) {
            // 起点与终点相同时先计起点：相邻的区间合并为一个
            if (nextStart < count && starts[nextStart] <= ends[nextEnd]) {
                if (open++ == 0) {
                    mergedStart = starts[nextStart];
                }
                nextStart++;
            } else {
                if (--open == 0) {
                    int mergedEnd = ends[nextEnd];
                    starts[merged] = mergedStart;
                    ends[merged] = mergedEnd;
                    merged++;
                }
                nextEnd++;
            }
        }
        count = merged;
    }

    private static Table table(FileChannel channel, long position, long length) {
        return new Table(channel, position, length);
    }

    /** 按块号递增查询 stsc：首项的起始块为 1，起始块严格递增，每块样本数大于 0。 */
    private static final class SamplesPerChunk {

        private final Table table;
        private long entriesLeft;
        private long nextFirstChunk;
        private long samplesPerChunk;

        SamplesPerChunk(Table table) throws IOException {
            this.table = table;
            this.entriesLeft = table.length / 12;
            nextFirstChunk = table.u32();
            Mp4Sanitizer.require(nextFirstChunk == 1, "stsc does not start at chunk 1");
        }

        long of(long chunk) throws IOException {
            while (nextFirstChunk == chunk) {
                advance();
            }
            return samplesPerChunk;
        }

        /** 块数用完后余下的表项同样校验。 */
        void verifyRest() throws IOException {
            while (entriesLeft > 0) {
                advance();
            }
        }

        private void advance() throws IOException {
            samplesPerChunk = table.u32();
            table.u32(); // 样本描述序号
            Mp4Sanitizer.require(samplesPerChunk > 0, "stsc entry without samples");
            if (--entriesLeft == 0) {
                nextFirstChunk = Long.MAX_VALUE;
                return;
            }
            long firstChunk = table.u32();
            Mp4Sanitizer.require(firstChunk > nextFirstChunk, "stsc chunks not increasing");
            nextFirstChunk = firstChunk;
        }
    }

    /** 顺序读取一张表；缓冲不超过表长，小表不占多余内存。 */
    private static final class Table {

        private final FileChannel channel;
        private final long length;
        private final long end;
        private final ByteBuffer buffer;
        private long position;

        Table(FileChannel channel, long position, long length) {
            this.channel = channel;
            this.position = position;
            this.length = length;
            this.end = position + length;
            this.buffer = ByteBuffer.allocate((int) Math.max(8, Math.min(MAX_BUFFER_BYTES, length)))
                    .limit(0);
        }

        long u32() throws IOException {
            fill(4);
            return Integer.toUnsignedLong(buffer.getInt());
        }

        long s64() throws IOException {
            fill(8);
            return buffer.getLong();
        }

        long sum(long values) throws IOException {
            long sum = 0;
            for (long i = 0; i < values; i++) {
                sum = Math.addExact(sum, u32());
            }
            return sum;
        }

        private void fill(int bytes) throws IOException {
            if (buffer.remaining() >= bytes) {
                return;
            }
            buffer.compact();
            buffer.limit(buffer.position() + (int) Math.min(buffer.remaining(), end - position));
            while (buffer.hasRemaining()) {
                int read = channel.read(buffer, position);
                if (read < 0) {
                    throw new EOFException();
                }
                position += read;
            }
            buffer.flip();
            if (buffer.remaining() < bytes) {
                // 表项数已按盒长校验，不应到达
                throw new EOFException("table exhausted");
            }
        }
    }
}
