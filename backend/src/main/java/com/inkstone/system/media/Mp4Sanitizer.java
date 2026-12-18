package com.inkstone.system.media;

import java.io.EOFException;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * mp4 去除隐私信息（api/system.md 4.5 第 6 条，NFR-021）：在文件上原地改写，长度与每个音视频数据的位置都不变，不需要修正块偏移。白名单之外的盒改为
 * {@code free} 并清零；时间、厂商代码与名称字段清零；视频、音频以外的轨道整轨清除；没有 {@code moof} 时，{@code mdat} 中不属于任何音视频样本的
 * 字节全部清零。
 *
 * <p>分两遍：第一遍只读，校验全部结构并算出音视频样本的区间，发现问题即拒绝，文件不变；第二遍按同样的规则重新遍历并写入。第二遍只依据不会被改写的
 * 字段（盒长、类型、版本、处理类型、标志）作判断，所以走的路径与第一遍相同；不保存逐个盒的改动，内存与盒的数量无关。只沿白名单中的容器向下解析，
 * 嵌套深度因此固定。
 */
final class Mp4Sanitizer {

    private static final byte[] FREE = "free".getBytes(StandardCharsets.US_ASCII);

    private static final Set<String> TOP_KEPT = Set.of("ftyp", "styp", "sidx", "mfra");
    private static final Set<String> STBL_KEPT = Set.of(
            "stsd", "stts", "ctts", "cslg", "stss", "stps", "stsh", "stsc", "stsz", "stco", "co64", "sdtp", "sbgp",
            "sgpd", "subs");
    private static final Set<String> TRAF_KEPT = Set.of("tfhd", "tfdt", "trun", "sdtp", "sbgp", "sgpd", "subs");
    private static final Set<String> VIDEO_ENTRY_KEPT = Set.of(
            "avcC", "hvcC", "vpcC", "av1C", "dvcC", "dvvC", "dvwC", "esds", "colr", "pasp", "clap", "fiel", "btrt",
            "mdcv", "clli", "amve", "SmDm", "CoLL");
    private static final Set<String> AUDIO_ENTRY_KEPT =
            Set.of("esds", "dOps", "dfLa", "dac3", "dec3", "btrt", "chnl", "chan", "srat");

    /** stsd 条目的字段偏移按规范从条目开头算起（含 8 字节的盒头）。 */
    private static final int ENTRY_HEADER_BYTES = 8;

    private final Mp4File file;
    private final boolean writes;
    private final Mp4SampleRanges samples;
    private final List<Mp4Track> tracks = new ArrayList<>();
    private boolean isFragmented;
    private int otherTracks;
    private int nextSampleRange;

    private Mp4Sanitizer(Mp4File file, boolean writes, Mp4SampleRanges samples) {
        this.file = file;
        this.writes = writes;
        this.samples = samples;
    }

    /**
     * @throws MediaRejectedException 结构损坏或无法确认去除干净，文件未被修改
     * @throws IOException 读写文件本身失败
     */
    static void sanitize(Path path) throws IOException {
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE)) {
            Mp4File file = new Mp4File(channel);
            // 上传上限为 100MB，不会到达；样本区间因此可以用 int 保存
            require(file.size() <= Integer.MAX_VALUE, "file too large");
            Mp4Sanitizer check = new Mp4Sanitizer(file, false, null);
            check.walk();
            Mp4SampleRanges samples = null;
            if (!check.isFragmented) {
                samples = Mp4SampleRanges.of(channel, file.size(), check.tracks);
                verifyInsideMdat(file, samples);
            }
            new Mp4Sanitizer(file, true, samples).walk();
            file.flush();
        } catch (EOFException e) {
            throw MediaRejectedException.corrupted(e);
        }
    }

    static void require(boolean condition, String reason) {
        if (!condition) {
            throw MediaRejectedException.corrupted(reason);
        }
    }

    /** 每个音视频块必须完整落在某一个顶层 mdat 的内容之内；合并后的区间满足即等价于每个块满足（区间不会跨过 mdat 的盒头）。 */
    private static void verifyInsideMdat(Mp4File file, Mp4SampleRanges samples) throws IOException {
        int[] next = {0};
        new Mp4Sanitizer(file, false, samples).children(0, file.size(), box -> {
            for (; next[0] < samples.count() && samples.start(next[0]) < box.end(); next[0]++) {
                require(
                        box.type().equals("mdat")
                                && samples.start(next[0]) >= box.contentStart()
                                && samples.end(next[0]) <= box.end(),
                        "chunk outside mdat");
            }
        });
        require(next[0] == samples.count(), "chunk outside mdat");
    }

    private void walk() throws IOException {
        int[] movies = {0};
        children(0, file.size(), box -> {
            switch (box.type()) {
                case "moov" -> {
                    movies[0]++;
                    movie(box);
                }
                case "moof" -> {
                    isFragmented = true;
                    fragment(box);
                }
                case "mdat" -> mediaData(box);
                default -> keepIf(TOP_KEPT, box);
            }
        });
        require(movies[0] == 1, "moov count " + movies[0]);
        // 分片 mp4 不改 mdat，其他轨道的数据无法清除
        require(!isFragmented || otherTracks == 0, "fragmented with other tracks");
    }

    private void movie(Box movie) throws IOException {
        int headers = count(movie, "mvhd");
        require(headers == 1, "mvhd count " + headers);
        children(movie, box -> {
            switch (box.type()) {
                case "mvhd" -> clearTimes(box);
                case "trak" -> track(box);
                case "mvex" -> {}
                default -> clear(box);
            }
        });
    }

    /** 每条轨道（含将被清除的）的 mdia、hdlr 必须恰好各一个，否则无法判断类型。 */
    private void track(Box trak) throws IOException {
        Box handler = only(only(trak, "mdia"), "hdlr");
        require(handler.contentSize() >= 12, "short hdlr");
        String handlerType = file.fourCc(handler.contentStart() + 8);
        if (!handlerType.equals("vide") && !handlerType.equals("soun")) {
            otherTracks++;
            clear(trak);
            return;
        }
        Mp4Track track = new Mp4Track(handlerType.equals("soun"));
        children(trak, box -> {
            switch (box.type()) {
                case "tkhd" -> clearTimes(box);
                case "edts" -> {}
                case "mdia" -> media(box, track);
                default -> clear(box);
            }
        });
        tracks.add(track);
    }

    private void media(Box mdia, Mp4Track track) throws IOException {
        only(mdia, "minf");
        children(mdia, box -> {
            switch (box.type()) {
                case "mdhd" -> clearTimes(box);
                case "hdlr" -> {
                    // 厂商代码与轨道名称；处理类型不动
                    zero(box.contentStart() + 4, box.contentStart() + 8);
                    zero(box.contentStart() + 12, box.end());
                }
                case "minf" -> mediaInformation(box, track);
                default -> clear(box);
            }
        });
    }

    private void mediaInformation(Box minf, Mp4Track track) throws IOException {
        only(minf, "stbl");
        children(minf, box -> {
            switch (box.type()) {
                case "vmhd", "smhd" -> {}
                case "dinf" ->
                    children(box, ref -> {
                        if (ref.type().equals("dref")) {
                            dataReferences(ref);
                        } else {
                            clear(ref);
                        }
                    });
                case "stbl" -> sampleTable(box, track);
                default -> clear(box);
            }
        });
    }

    /** 数据必须在本文件内（标志最低位为 1）；条目中位置之类的其余内容清零。 */
    private void dataReferences(Box dref) throws IOException {
        require(dref.contentSize() >= 8, "short dref");
        entries(dref, dref.contentStart() + 8, file.u32(dref.contentStart() + 4), entry -> {
            require(entry.contentSize() >= 4, "short dref entry");
            require((file.u8(entry.contentStart() + 3) & 1) == 1, "external data reference");
            zero(entry.contentStart() + 4, entry.end());
        });
    }

    private void sampleTable(Box stbl, Mp4Track track) throws IOException {
        only(stbl, "stsd");
        Box stsc = only(stbl, "stsc");
        Box stsz = only(stbl, "stsz");
        require(count(stbl, "stz2") == 0, "stz2");
        boolean hasLargeOffsets = count(stbl, "co64") > 0;
        Box offsets = only(stbl, hasLargeOffsets ? "co64" : "stco");
        require(count(stbl, hasLargeOffsets ? "stco" : "co64") == 0, "stco and co64");

        track.samplesPerChunkEntries = entryCount(stsc, 8, 12);
        track.samplesPerChunkAt = stsc.contentStart() + 8;
        require(stsz.contentSize() >= 12, "short stsz");
        track.sampleSize = file.u32(stsz.contentStart() + 4);
        track.sampleCount = file.u32(stsz.contentStart() + 8);
        track.sampleSizesAt = stsz.contentStart() + 12;
        require(track.sampleSize != 0 || track.sampleCount * 4 <= stsz.contentSize() - 12, "stsz entries");
        track.hasLargeOffsets = hasLargeOffsets;
        track.chunkCount = entryCount(offsets, 8, hasLargeOffsets ? 8 : 4);
        track.chunkOffsetsAt = offsets.contentStart() + 8;

        children(stbl, box -> {
            if (box.type().equals("stsd")) {
                sampleDescriptions(box, track);
            } else {
                keepIf(STBL_KEPT, box);
            }
        });
    }

    /** 表项数乘以表项长度不得超过盒内容。 */
    private long entryCount(Box table, int headerBytes, int entryBytes) throws IOException {
        require(table.contentSize() >= headerBytes, "short " + table.type());
        long entries = file.u32(table.contentStart() + headerBytes - 4);
        require(entries * entryBytes <= table.contentSize() - headerBytes, table.type() + " entries");
        return entries;
    }

    private void sampleDescriptions(Box stsd, Mp4Track track) throws IOException {
        require(stsd.contentSize() >= 8, "short stsd");
        int version = file.u8(stsd.contentStart());
        entries(stsd, stsd.contentStart() + 8, file.u32(stsd.contentStart() + 4), entry -> {
            if (track.isAudio) {
                audioEntry(entry, version, track);
            } else {
                videoEntry(entry);
            }
        });
    }

    private void videoEntry(Box entry) throws IOException {
        long start = entry.contentStart() - ENTRY_HEADER_BYTES;
        require(entry.end() >= start + 86, "short video entry");
        // 厂商代码等保留字段、编码器名称
        zero(start + 16, start + 32);
        zero(start + 50, start + 82);
        keepOnly(start + 86, entry.end(), VIDEO_ENTRY_KEPT);
    }

    private void audioEntry(Box entry, int stsdVersion, Mp4Track track) throws IOException {
        long start = entry.contentStart() - ENTRY_HEADER_BYTES;
        require(entry.end() >= start + 36, "short audio entry");
        int version = file.u16(start + 16);
        // 旧版本（QuickTime）的条目更长，字段位置不同
        require(version == 0 || (version == 1 && stsdVersion == 1), "audio entry version " + version);
        zero(start + 20, start + 24);
        long channels = file.u16(start + 24);
        long bitsPerSample = file.u16(start + 26);
        track.maxFrameBits = Math.max(track.maxFrameBits, channels * bitsPerSample);
        keepOnly(start + 36, entry.end(), AUDIO_ENTRY_KEPT);
    }

    private void fragment(Box moof) throws IOException {
        children(moof, box -> {
            switch (box.type()) {
                case "mfhd" -> {}
                case "traf" -> keepOnly(box.contentStart(), box.end(), TRAF_KEPT);
                default -> clear(box);
            }
        });
    }

    /** 不属于任何音视频样本的字节写 0；音视频区间已按位置排序，且都在某个 mdat 之内。分片 mp4 不改。 */
    private void mediaData(Box mdat) throws IOException {
        if (samples == null) {
            return;
        }
        long position = mdat.contentStart();
        for (; nextSampleRange < samples.count() && samples.start(nextSampleRange) < mdat.end(); nextSampleRange++) {
            zero(position, samples.start(nextSampleRange));
            position = samples.end(nextSampleRange);
        }
        zero(position, mdat.end());
    }

    /** 版本 0 为偏移 4 起 8 字节，版本 1 为 16 字节；时长、矩阵、宽高等不动。 */
    private void clearTimes(Box box) throws IOException {
        require(box.contentSize() >= 4, "short " + box.type());
        int version = file.u8(box.contentStart());
        require(version <= 1, box.type() + " version " + version);
        int timeBytes = version == 0 ? 8 : 16;
        require(box.contentSize() >= 4 + timeBytes, "short " + box.type());
        zero(box.contentStart() + 4, box.contentStart() + 4 + timeBytes);
    }

    private void keepOnly(long from, long to, Set<String> kept) throws IOException {
        children(from, to, box -> keepIf(kept, box));
    }

    private void keepIf(Set<String> kept, Box box) throws IOException {
        if (!kept.contains(box.type())) {
            clear(box);
        }
    }

    /** 类型改为 free，盒头之后的内容（含 uuid 的标识）全部写 0，长度字段不动。 */
    private void clear(Box box) throws IOException {
        if (writes) {
            file.write(box.start() + 4, FREE);
        }
        zero(box.contentStart(), box.end());
    }

    private void zero(long from, long to) throws IOException {
        if (writes && from < to) {
            file.zero(from, to);
        }
    }

    private Box only(Box container, String type) throws IOException {
        Box[] found = new Box[1];
        int count = count(container, type, found);
        require(count == 1, type + " count " + count);
        return found[0];
    }

    private int count(Box container, String type) throws IOException {
        return count(container, type, new Box[1]);
    }

    private int count(Box container, String type, Box[] found) throws IOException {
        int[] count = {0};
        children(container, box -> {
            if (box.type().equals(type)) {
                count[0]++;
                found[0] = box;
            }
        });
        return count[0];
    }

    private void children(Box container, BoxVisitor visitor) throws IOException {
        children(container.contentStart(), container.end(), visitor);
    }

    /** 依次访问 [from, to) 中首尾相接的盒，必须正好到 {@code to}。 */
    private void children(long from, long to, BoxVisitor visitor) throws IOException {
        for (long position = from; position < to; ) {
            Box box = box(position, to);
            visitor.visit(box);
            position = box.end();
        }
    }

    /** 恰好 {@code count} 个首尾相接的条目，正好到容器末尾（stsd、dref）。 */
    private void entries(Box container, long from, long count, BoxVisitor visitor) throws IOException {
        long position = from;
        // 每个条目至少 8 字节，循环次数受容器长度限制
        for (long i = 0; i < count; i++) {
            Box entry = box(position, container.end());
            visitor.visit(entry);
            position = entry.end();
        }
        require(position == container.end(), container.type() + " entry count");
    }

    /** 盒长为 0、小于盒头或超出上级盒，以及上级盒末尾剩余 1～7 字节，都无法确认结构 → 26008。 */
    private Box box(long position, long parentEnd) throws IOException {
        require(parentEnd - position >= 8, "trailing bytes at " + position);
        long size = file.u32(position);
        String type = file.fourCc(position + 4);
        int headerBytes = 8;
        if (size == 1) {
            require(parentEnd - position >= 16, "truncated box header at " + position);
            size = file.s64(position + 8);
            headerBytes = 16;
        }
        require(size >= headerBytes, "box size " + size + " at " + position);
        require(size <= parentEnd - position, "box beyond parent at " + position);
        return new Box(type, position, headerBytes, position + size);
    }

    @FunctionalInterface
    private interface BoxVisitor {

        void visit(Box box) throws IOException;
    }

    private record Box(String type, long start, int headerBytes, long end) {

        long contentStart() {
            return start + headerBytes;
        }

        long contentSize() {
            return end - contentStart();
        }
    }
}
