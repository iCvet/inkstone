package com.inkstone.system.media;

/** 一条保留的轨道（视频或音频）中计算样本位置所需的采样表，位置为表项在文件中的起点，表项数已按盒长校验。 */
final class Mp4Track {

    final boolean isAudio;

    /** 音频条目的「声道数 × 位深」中的最大值，用于判断统一样本大小是否可信。 */
    long maxFrameBits;

    long samplesPerChunkAt;
    long samplesPerChunkEntries;

    /** 统一的样本大小；为 0 时各样本的大小在 {@link #sampleSizesAt} 处逐个列出。 */
    long sampleSize;

    long sampleCount;
    long sampleSizesAt;

    long chunkOffsetsAt;
    long chunkCount;
    boolean hasLargeOffsets;

    Mp4Track(boolean isAudio) {
        this.isAudio = isAudio;
    }
}
