package com.inkstone.support;

import static com.inkstone.support.MediaSamples.ascii;
import static com.inkstone.support.MediaSamples.box;
import static com.inkstone.support.MediaSamples.concat;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;

/**
 * 由代码生成 mp4（REQ-008-AC12 的 V1 / V1b / V2 / V3 等）：视频轨与音频轨带完整的采样表，音视频块在 mdat 中交错存放；可选植入位置、设备、
 * 软件、时间等信息与记录连续定位的元数据轨。每个植入的文字都以 {@link PrivacySamples#PLANT} 开头。默认的样本数据是伪随机字节，不是真实编码；
 * 也可以传入真实编码的轨道（{@link #track}）。
 */
public final class Mp4Builder {

    /** V3 元数据轨样本与样本之间的无主数据块中的坐标串。 */
    public static final String GPS = PrivacySamples.PLANT + "-GPS-31.2304N-121.4737E";

    private static final long PLANTED_TIME = 3_900_000_000L;
    private static final int MOVIE_TIMESCALE = 1000;
    private static final byte[] XMP_UUID = HexFormat.of().parseHex("be7acfcb97a942e89c71999491e3afac");

    /**
     * 一条轨道。
     *
     * @param sampleEntry stsd 中的一个条目（含盒头）
     * @param duration 以 {@code timescale} 计
     * @param sampleSize 不为 0 时 stsz 写统一的样本大小（各样本须为该长度）
     * @param syncSamples 关键帧序号（从 1 起）；为 null 时不写 stss（全部为关键帧）
     */
    public record Track(
            String handler,
            byte[] sampleEntry,
            List<byte[]> samples,
            int timescale,
            long duration,
            int samplesPerChunk,
            int width,
            int height,
            long sampleSize,
            int[] syncSamples) {}

    /** 写出的文件中各部分的位置，[起点, 终点)。 */
    public record Layout(List<long[]> mediaSamples, List<long[]> planted) {}

    private final List<Track> tracks = new ArrayList<>();
    private String brand = "isom";
    private boolean hasCommonPlants;
    private boolean hasUserData;
    private boolean hasAppleMetadata;
    private boolean hasLocationTrack;
    private boolean isRotated;
    private boolean isMovieLast;
    private boolean hasLargeOffsets;
    private boolean hasLargeSizes;
    private boolean isVersion1;
    private boolean pointsLocationAtVideo;

    /** V1：视频轨 + 音频轨，位置、创建 / 修改时间、设备、软件，画面旋转 90°。 */
    public static Mp4Builder v1() {
        return synthetic(640, 360, 3000).planted().rotated();
    }

    /** V2：位置与设备写在 iPhone 导出视频常见的元数据键值表中，设备为另一品牌型号。 */
    public static Mp4Builder v2() {
        return synthetic(640, 360, 3000).appleMetadata().rotated();
    }

    /** V3：V1 另加记录连续定位的元数据轨，以及写在音视频样本之间、不属于任何轨道的坐标块。 */
    public static Mp4Builder v3() {
        return v1().locationTrack();
    }

    /** 伪随机数据的视频轨（4 个样本、每块 2 个）与音频轨（5 个样本、每块 3 个，最后一块 2 个）。 */
    public static Mp4Builder synthetic(int width, int height, long durationMillis) {
        return new Mp4Builder()
                .track(new Track(
                        "vide",
                        videoEntry("avc1", width, height, box("avcC", bytes(new Random(3), 24))),
                        samples(1, 4, 300, 900),
                        MOVIE_TIMESCALE,
                        durationMillis,
                        2,
                        width,
                        height,
                        0,
                        new int[] {1, 3}))
                .track(new Track(
                        "soun",
                        audioEntry("mp4a", 0, 2, 16, 48_000, esds(new byte[] {0x11, (byte) 0x90})),
                        samples(2, 5, 100, 250),
                        MOVIE_TIMESCALE,
                        durationMillis,
                        3,
                        0,
                        0,
                        0,
                        null));
    }

    /** 只有一条轨道：处理类型为 {@code soun} 时为音频轨，否则为改了处理类型的视频轨。 */
    public static Mp4Builder single(String brand, String handler, int width, int height, long durationMillis) {
        Mp4Builder builder = synthetic(width, height, durationMillis);
        builder.brand = brand;
        Track track = handler.equals("soun") ? builder.tracks.getLast() : builder.tracks.getFirst();
        builder.tracks.clear();
        return builder.track(new Track(
                handler,
                track.sampleEntry,
                track.samples,
                track.timescale,
                track.duration,
                track.samplesPerChunk,
                width,
                height,
                0,
                track.syncSamples));
    }

    /**
     * 约 {@code bytes} 字节的 V3（耗时与内存）：视频样本各 64KB、音频样本各 2KB，内容重复，每轮一个视频块、一个音频块（2 个样本）。
     */
    public static Mp4Builder large(long bytes) {
        int rounds = (int) (bytes / (64 * 1024 + 2 * 2048));
        byte[] video = bytes(new Random(5), 64 * 1024);
        byte[] audio = bytes(new Random(6), 2048);
        return new Mp4Builder()
                .track(new Track(
                        "vide",
                        videoEntry("avc1", 1920, 1080, box("avcC", bytes(new Random(3), 24))),
                        Collections.nCopies(rounds, video),
                        MOVIE_TIMESCALE,
                        170_000,
                        1,
                        1920,
                        1080,
                        0,
                        new int[] {1}))
                .track(new Track(
                        "soun",
                        audioEntry("mp4a", 0, 2, 16, 48_000, esds(new byte[] {0x11, (byte) 0x90})),
                        Collections.nCopies(2 * rounds, audio),
                        MOVIE_TIMESCALE,
                        170_000,
                        2,
                        0,
                        0,
                        0,
                        null))
                .planted()
                .locationTrack();
    }

    /**
     * 采样表最大化的视频（解析耗时与内存的最坏情形），直接写入文件：一条 64 × 64 的视频轨，{@code chunks} 个块，每块 1 个 1 字节的样本（统一样本
     * 大小），样本为 0x55，块与块之间各隔 1 个不属于任何样本的 0x77。块偏移表约占 4 × {@code chunks} 字节，mdat 为 2 × {@code chunks} 字节。
     */
    public static void manyChunks(Path file, int chunks) {
        Mp4Builder builder = new Mp4Builder();
        Track track = new Track(
                "vide",
                videoEntry("avc1", 64, 64, box("avcC", new byte[8])),
                List.of(new byte[1]),
                MOVIE_TIMESCALE,
                1000,
                1,
                64,
                64,
                1,
                null);
        byte[] tables = concat(
                box("stsd", concat(new byte[] {0, 0, 0, 0, 0, 0, 0, 1}, track.sampleEntry)),
                box(
                        "stts",
                        ByteBuffer.allocate(16)
                                .putInt(0)
                                .putInt(1)
                                .putInt(chunks)
                                .putInt(0)
                                .array()),
                box(
                        "stsc",
                        ByteBuffer.allocate(20)
                                .putInt(0)
                                .putInt(1)
                                .putInt(1)
                                .putInt(1)
                                .putInt(1)
                                .array()),
                box(
                        "stsz",
                        ByteBuffer.allocate(12)
                                .putInt(0)
                                .putInt(1)
                                .putInt(chunks)
                                .array()));
        long stco = 16 + 4L * chunks;
        long stbl = 8 + tables.length + stco;
        byte[] minfHead = concat(mediaHeader("vide"), builder.dataInformation());
        byte[] mdiaHead =
                concat(box("mdhd", builder.headerFields(MOVIE_TIMESCALE, 1000, false)), builder.handler("vide"));
        byte[] tkhd = box("tkhd", builder.trackHeader(track, 1));
        byte[] mvhd = box("mvhd", builder.headerFields(MOVIE_TIMESCALE, 1000, true));
        long minf = 8 + minfHead.length + stbl;
        long mdia = 8 + mdiaHead.length + minf;
        long trak = 8 + tkhd.length + mdia;
        long moov = 8 + mvhd.length + trak;
        byte[] ftyp = box("ftyp", concat(ascii("isom"), new byte[4], ascii("isom")));
        long mdatContent = ftyp.length + moov + 8;
        try (DataOutputStream out =
                new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file), 1 << 16))) {
            out.write(ftyp);
            out.write(header("moov", moov - 8, false));
            out.write(mvhd);
            out.write(header("trak", trak - 8, false));
            out.write(tkhd);
            out.write(header("mdia", mdia - 8, false));
            out.write(mdiaHead);
            out.write(header("minf", minf - 8, false));
            out.write(minfHead);
            out.write(header("stbl", stbl - 8, false));
            out.write(tables);
            out.write(header("stco", stco - 8, false));
            out.writeInt(0);
            out.writeInt(chunks);
            for (int i = 0; i < chunks; i++) {
                out.writeInt((int) (mdatContent + 2L * i));
            }
            out.write(header("mdat", 2L * chunks, false));
            for (int i = 0; i < chunks; i++) {
                out.writeByte(0x55);
                out.writeByte(0x77);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Mp4Builder track(Track track) {
        tracks.add(track);
        return this;
    }

    /** 时间、厂商代码、轨道与编码器名称、XMP、残留数据等，以及 moov 与轨道中的 udta（©xyz 位置、品牌、型号、软件）。 */
    public Mp4Builder planted() {
        hasCommonPlants = true;
        hasUserData = true;
        return this;
    }

    /** 同 {@link #planted()}，但位置与设备写在 moov/meta 的键值表中，没有 udta。 */
    public Mp4Builder appleMetadata() {
        hasCommonPlants = true;
        hasAppleMetadata = true;
        brand = "mp42";
        return this;
    }

    public Mp4Builder locationTrack() {
        hasLocationTrack = true;
        return this;
    }

    /** 恶意构造：元数据轨的块偏移指向视频的第一个块。 */
    public Mp4Builder locationPointingAtVideo() {
        pointsLocationAtVideo = true;
        return locationTrack();
    }

    public Mp4Builder rotated() {
        isRotated = true;
        return this;
    }

    /** moov 在 mdat 之后（V1b）。 */
    public Mp4Builder movieLast() {
        isMovieLast = true;
        return this;
    }

    /** 块偏移用 co64。 */
    public Mp4Builder largeOffsets() {
        hasLargeOffsets = true;
        return this;
    }

    /** moov 与 mdat 用 64 位盒长。 */
    public Mp4Builder largeSizes() {
        hasLargeSizes = true;
        return this;
    }

    /** mvhd、tkhd、mdhd 用版本 1（64 位时间）。 */
    public Mp4Builder version1() {
        isVersion1 = true;
        return this;
    }

    public byte[] build() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out);
        return out.toByteArray();
    }

    public Layout writeTo(Path file) {
        try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(file), 1 << 16)) {
            return write(out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Layout write(OutputStream out) {
        List<Track> all = new ArrayList<>(tracks);
        if (hasLocationTrack) {
            all.add(locationTrackOf(tracks.getFirst()));
        }
        MediaData data = new MediaData(all);
        byte[] head = concat(
                box("ftyp", concat(ascii(brand), new byte[4], ascii("isom"), ascii("avc1"))),
                hasCommonPlants ? uuidXmp() : new byte[0],
                hasCommonPlants ? box("free", ascii(PrivacySamples.PLANT + "-free-residue")) : new byte[0]);
        int mdatHeader = hasLargeSizes ? 16 : 8;
        long movieLength = movie(all, data, 0).length;
        long base = head.length + (isMovieLast ? 0 : movieLength) + mdatHeader;
        byte[] movie = movie(all, data, base);
        try {
            out.write(head);
            if (!isMovieLast) {
                out.write(movie);
            }
            out.write(header("mdat", data.length, hasLargeSizes));
            data.writeTo(out);
            if (isMovieLast) {
                out.write(movie);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return data.layout(base);
    }

    private byte[] movie(List<Track> all, MediaData data, long base) {
        long movieDuration = 0;
        for (Track track : all) {
            movieDuration = Math.max(movieDuration, track.duration * MOVIE_TIMESCALE / track.timescale);
        }
        List<byte[]> parts = new ArrayList<>();
        parts.add(box("mvhd", headerFields(MOVIE_TIMESCALE, movieDuration, true)));
        for (int i = 0; i < all.size(); i++) {
            long[] offsets = data.offsets(i, base);
            if (pointsLocationAtVideo && all.get(i).handler.equals("meta")) {
                Arrays.fill(offsets, data.offsets(0, base)[0]);
            }
            parts.add(trak(all.get(i), i + 1, offsets));
        }
        if (hasUserData) {
            parts.add(box(
                    "udta",
                    concat(
                            qtString("xyz", "-xyz+31.2304+121.4737/"),
                            qtString("mak", "-make-Xiaomi"),
                            qtString("mod", "-model-14 Ultra"),
                            qtString("swr", "-software-MIUI Camera"),
                            qtString("day", "-day-2026-12-01T10:00:00+0800"))));
        }
        if (hasAppleMetadata) {
            parts.add(appleMeta());
        }
        byte[] content = concat(parts.toArray(byte[][]::new));
        return hasLargeSizes ? concat(header("moov", content.length, true), content) : box("moov", content);
    }

    private byte[] trak(Track track, int id, long[] offsets) {
        boolean isVideo = track.handler.equals("vide");
        List<byte[]> parts = new ArrayList<>();
        parts.add(box("tkhd", trackHeader(track, id)));
        if (hasCommonPlants && isVideo) {
            // 编辑列表：整段从 0 起，速率 1
            parts.add(box(
                    "edts",
                    box(
                            "elst",
                            ByteBuffer.allocate(20)
                                    .putInt(0)
                                    .putInt(1)
                                    .putInt((int) (track.duration * MOVIE_TIMESCALE / track.timescale))
                                    .putInt(0)
                                    .putInt(0x00010000)
                                    .array())));
        }
        parts.add(box(
                "mdia",
                concat(
                        box("mdhd", headerFields(track.timescale, track.duration, false)),
                        handler(track.handler),
                        box(
                                "minf",
                                concat(mediaHeader(track.handler), dataInformation(), sampleTable(track, offsets))))));
        if (hasUserData) {
            parts.add(box("udta", qtString("nam", "-track-name")));
        }
        return box("trak", concat(parts.toArray(byte[][]::new)));
    }

    /** mvhd / mdhd 的版本与时间之后的字段；mvhd 另有速率、音量、矩阵与下一轨道号。 */
    private byte[] headerFields(int timescale, long duration, boolean isMovie) {
        ByteBuffer fields = ByteBuffer.allocate(isMovie ? 112 : 36);
        fields.putInt(isVersion1 ? 0x01000000 : 0);
        putTimes(fields);
        fields.putInt(timescale);
        putDuration(fields, duration);
        if (isMovie) {
            fields.putInt(0x00010000).putShort((short) 0x0100).put(new byte[10]);
            putMatrix(fields, false, 0);
            fields.put(new byte[24]).putInt(9);
        } else {
            fields.putShort((short) 0x55C4).putShort((short) 0);
        }
        return trimmed(fields);
    }

    private byte[] trackHeader(Track track, int id) {
        ByteBuffer fields = ByteBuffer.allocate(96);
        fields.putInt((isVersion1 ? 0x01000000 : 0) | 0x000003);
        putTimes(fields);
        fields.putInt(id).putInt(0);
        putDuration(fields, track.duration * MOVIE_TIMESCALE / track.timescale);
        fields.put(new byte[8]).putShort((short) 0).putShort((short) 0);
        fields.putShort((short) (track.handler.equals("soun") ? 0x0100 : 0)).putShort((short) 0);
        putMatrix(fields, isRotated && track.handler.equals("vide"), track.height);
        fields.putInt(track.width << 16).putInt(track.height << 16);
        return trimmed(fields);
    }

    private void putTimes(ByteBuffer fields) {
        long created = hasCommonPlants ? PLANTED_TIME : 0;
        long modified = hasCommonPlants ? PLANTED_TIME + 1 : 0;
        if (isVersion1) {
            fields.putLong(created).putLong(modified);
        } else {
            fields.putInt((int) created).putInt((int) modified);
        }
    }

    private void putDuration(ByteBuffer fields, long duration) {
        if (isVersion1) {
            fields.putLong(duration);
        } else {
            fields.putInt((int) duration);
        }
    }

    /** 旋转 90° 的矩阵带平移量（手机竖拍）。 */
    private static void putMatrix(ByteBuffer fields, boolean isRotated, int height) {
        if (isRotated) {
            fields.putInt(0).putInt(0x00010000).putInt(0);
            fields.putInt(0xFFFF0000).putInt(0).putInt(0);
            fields.putInt(height << 16).putInt(0).putInt(0x40000000);
        } else {
            fields.putInt(0x00010000).putInt(0).putInt(0);
            fields.putInt(0).putInt(0x00010000).putInt(0);
            fields.putInt(0).putInt(0).putInt(0x40000000);
        }
    }

    /** 版本与标志之后：预定义（QuickTime 的组件类型）、处理类型、保留（厂商代码）、名称。 */
    private byte[] handler(String type) {
        return box(
                "hdlr",
                concat(
                        new byte[4],
                        hasCommonPlants ? ascii("mhlr") : new byte[4],
                        ascii(type),
                        hasCommonPlants ? ascii("appl") : new byte[4],
                        new byte[8],
                        hasCommonPlants ? ascii(PrivacySamples.PLANT + "-handler-name") : new byte[0],
                        new byte[1]));
    }

    private static byte[] mediaHeader(String handler) {
        return switch (handler) {
            case "vide" -> box("vmhd", concat(new byte[] {0, 0, 0, 1}, new byte[8]));
            case "soun" -> box("smhd", new byte[8]);
            default -> box("nmhd", new byte[4]);
        };
    }

    /** 一个「数据在本文件内」的条目；植入时条目后另带一段位置文字。 */
    private byte[] dataInformation() {
        byte[] entry = box(
                "url ",
                concat(new byte[] {0, 0, 0, 1}, hasCommonPlants ? ascii(PrivacySamples.PLANT + "-url") : new byte[0]));
        return box("dinf", box("dref", concat(new byte[] {0, 0, 0, 0, 0, 0, 0, 1}, entry)));
    }

    private byte[] sampleTable(Track track, long[] offsets) {
        List<byte[]> parts = new ArrayList<>();
        parts.add(box("stsd", concat(new byte[] {0, 0, 0, 0, 0, 0, 0, 1}, sampleEntry(track))));
        parts.add(box("stts", timeToSample(track)));
        if (track.syncSamples != null) {
            ByteBuffer stss = ByteBuffer.allocate(8 + 4 * track.syncSamples.length)
                    .putInt(0)
                    .putInt(track.syncSamples.length);
            for (int sample : track.syncSamples) {
                stss.putInt(sample);
            }
            parts.add(box("stss", stss.array()));
        }
        parts.add(box("stsc", sampleToChunk(track)));
        parts.add(box("stsz", sampleSizes(track)));
        ByteBuffer chunks = ByteBuffer.allocate(8 + offsets.length * (hasLargeOffsets ? 8 : 4))
                .putInt(0)
                .putInt(offsets.length);
        for (long offset : offsets) {
            if (hasLargeOffsets) {
                chunks.putLong(offset);
            } else {
                chunks.putInt((int) offset);
            }
        }
        parts.add(box(hasLargeOffsets ? "co64" : "stco", chunks.array()));
        if (hasCommonPlants) {
            // 不在白名单中的盒
            parts.add(box("saiz", ascii(PrivacySamples.PLANT + "-saiz")));
        }
        return box("stbl", concat(parts.toArray(byte[][]::new)));
    }

    /** 植入时把厂商代码与编码器名称写进条目的保留字段。 */
    private byte[] sampleEntry(Track track) {
        byte[] entry = track.sampleEntry.clone();
        if (hasCommonPlants && track.handler.equals("vide")) {
            System.arraycopy(ascii(PrivacySamples.PLANT + "-vendor"), 0, entry, 16, 16);
            byte[] compressor = ascii(PrivacySamples.PLANT + "-encoder");
            entry[50] = (byte) compressor.length;
            System.arraycopy(compressor, 0, entry, 51, compressor.length);
            return withChild(entry, box("uuid", concat(XMP_UUID, ascii(PrivacySamples.PLANT + "-entry"))));
        }
        if (hasCommonPlants && track.handler.equals("soun")) {
            System.arraycopy(ascii("appl"), 0, entry, 20, 4);
            return withChild(entry, box("wave", ascii(PrivacySamples.PLANT + "-wave")));
        }
        return entry;
    }

    private static byte[] withChild(byte[] entry, byte[] child) {
        byte[] result = concat(entry, child);
        ByteBuffer.wrap(result).putInt(0, result.length);
        return result;
    }

    /** 每个样本时长相同，余数加在最后一个样本上。 */
    private static byte[] timeToSample(Track track) {
        int count = track.samples.size();
        long delta = track.duration / count;
        long last = track.duration - delta * (count - 1);
        ByteBuffer stts = ByteBuffer.allocate(24).putInt(0);
        if (last == delta || count == 1) {
            stts.putInt(1).putInt(count).putInt((int) last);
        } else {
            stts.putInt(2).putInt(count - 1).putInt((int) delta).putInt(1).putInt((int) last);
        }
        return trimmed(stts);
    }

    private static byte[] sampleToChunk(Track track) {
        int count = track.samples.size();
        int perChunk = track.samplesPerChunk;
        int chunks = Math.ceilDiv(count, perChunk);
        int rest = count - perChunk * (chunks - 1);
        ByteBuffer stsc = ByteBuffer.allocate(32).putInt(0);
        if (rest == perChunk) {
            stsc.putInt(1).putInt(1).putInt(perChunk).putInt(1);
        } else if (chunks == 1) {
            stsc.putInt(1).putInt(1).putInt(rest).putInt(1);
        } else {
            stsc.putInt(2).putInt(1).putInt(perChunk).putInt(1);
            stsc.putInt(chunks).putInt(rest).putInt(1);
        }
        return trimmed(stsc);
    }

    private static byte[] sampleSizes(Track track) {
        if (track.sampleSize != 0) {
            return ByteBuffer.allocate(12)
                    .putInt(0)
                    .putInt((int) track.sampleSize)
                    .putInt(track.samples.size())
                    .array();
        }
        ByteBuffer stsz = ByteBuffer.allocate(12 + 4 * track.samples.size())
                .putInt(0)
                .putInt(0)
                .putInt(track.samples.size());
        for (byte[] sample : track.samples) {
            stsz.putInt(sample.length);
        }
        return stsz.array();
    }

    /** iPhone 导出视频常见的写法：moov/meta 中 mdta 键与 ilst 值。 */
    private static byte[] appleMeta() {
        String[][] items = {
            {"com.apple.quicktime.location.ISO6709", "-iso6709+31.2304+121.4737+004.000/"},
            {"com.apple.quicktime.make", "-make-Apple"},
            {"com.apple.quicktime.model", "-model-iPhone 15"},
            {"com.apple.quicktime.software", "-software-17.4"},
            {"com.apple.quicktime.creationdate", "-creationdate-2026-12-01T10:00:00+0800"}
        };
        List<byte[]> keys = new ArrayList<>();
        List<byte[]> values = new ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            keys.add(box("mdta", ascii(items[i][0])));
            byte[] data =
                    box("data", concat(new byte[] {0, 0, 0, 1, 0, 0, 0, 0}, ascii(PrivacySamples.PLANT + items[i][1])));
            values.add(concat(
                    ByteBuffer.allocate(8).putInt(data.length + 8).putInt(i + 1).array(), data));
        }
        byte[] keyBox = box(
                "keys",
                concat(
                        ByteBuffer.allocate(8).putInt(0).putInt(items.length).array(),
                        concat(keys.toArray(byte[][]::new))));
        byte[] handler = box("hdlr", concat(new byte[8], ascii("mdta"), new byte[13]));
        return box("meta", concat(handler, keyBox, box("ilst", concat(values.toArray(byte[][]::new)))));
    }

    private static byte[] uuidXmp() {
        return box(
                "uuid",
                concat(
                        XMP_UUID,
                        ascii("<x:xmpmeta xmlns:x='adobe:ns:meta/'><rdf:Description exif:GPSLatitude='"
                                + PrivacySamples.PLANT
                                + "-xmp'/></x:xmpmeta>")));
    }

    /** QuickTime 的 ©xxx 文字：长度、语言、内容。 */
    private static byte[] qtString(String code, String text) {
        byte[] value = ascii(PrivacySamples.PLANT + text);
        byte[] content = concat(
                ByteBuffer.allocate(4)
                        .putShort((short) value.length)
                        .putShort((short) 0x15C7)
                        .array(),
                value);
        byte[] type = concat(new byte[] {(byte) 0xA9}, ascii(code));
        return concat(ByteBuffer.allocate(4).putInt(content.length + 8).array(), type, content);
    }

    /** 记录连续定位的元数据轨（mett 条目），每秒一个坐标样本。 */
    private static Track locationTrackOf(Track video) {
        byte[] entry = concat(
                new byte[8],
                new byte[] {0, 0, 0, 0, 0, 0, 0, 1},
                new byte[1],
                ascii("application/" + PrivacySamples.PLANT + "-gps"),
                new byte[1]);
        ByteBuffer.wrap(entry).putInt(entry.length).put(ascii("mett"));
        List<byte[]> samples = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            samples.add(ascii(GPS + "#" + i));
        }
        return new Track("meta", entry, samples, video.timescale, video.duration, 1, 0, 0, 0, null);
    }

    /**
     * 视频条目（ISO 14496-12 VisualSampleEntry）：从条目开头算起，16～31 为保留字段，32 宽、34 高，50～81 编码器名称，86 起为子盒。
     *
     * @param children 编码配置（avcC 等）与其他子盒
     */
    public static byte[] videoEntry(String format, int width, int height, byte[]... children) {
        ByteBuffer entry = ByteBuffer.allocate(86);
        entry.position(4);
        entry.put(ascii(format)).put(new byte[6]).putShort((short) 1);
        entry.put(new byte[16]).putShort((short) width).putShort((short) height);
        entry.putInt(0x00480000).putInt(0x00480000).putInt(0).putShort((short) 1);
        entry.put(new byte[32]).putShort((short) 0x18).putShort((short) -1);
        byte[] result = concat(entry.array(), concat(children));
        ByteBuffer.wrap(result).putInt(0, result.length);
        return result;
    }

    /** 音频条目（AudioSampleEntry）：16 版本、20～23 厂商代码、24 声道数、26 位深、32 采样率，36 起为子盒。 */
    public static byte[] audioEntry(
            String format, int version, int channels, int bitsPerSample, int sampleRate, byte[]... children) {
        ByteBuffer entry = ByteBuffer.allocate(36);
        entry.position(4);
        entry.put(ascii(format)).put(new byte[6]).putShort((short) 1);
        entry.putShort((short) version).putShort((short) 0).putInt(0);
        entry.putShort((short) channels)
                .putShort((short) bitsPerSample)
                .putShort((short) 0)
                .putShort((short) 0);
        entry.putInt(sampleRate << 16);
        byte[] result = concat(entry.array(), concat(children));
        ByteBuffer.wrap(result).putInt(0, result.length);
        return result;
    }

    /** AAC 的 esds：ES 描述 → 解码配置（MPEG-4 音频）→ 解码器专用信息（AudioSpecificConfig）。 */
    public static byte[] esds(byte[] audioSpecificConfig) {
        byte[] specific = descriptor(0x05, audioSpecificConfig);
        byte[] config = descriptor(
                0x04,
                concat(
                        new byte[] {0x40, 0x15, 0, 0, 0},
                        new byte[] {0, 1, (byte) 0xF4, 0, 0, 1, (byte) 0xF4, 0},
                        specific));
        byte[] es = descriptor(0x03, concat(new byte[] {0, 1, 0}, config, descriptor(0x06, new byte[] {2})));
        return box("esds", concat(new byte[4], es));
    }

    private static byte[] descriptor(int tag, byte[] content) {
        return concat(new byte[] {(byte) tag, (byte) content.length}, content);
    }

    private static byte[] header(String type, long contentLength, boolean isLarge) {
        if (isLarge) {
            return ByteBuffer.allocate(16)
                    .putInt(1)
                    .put(ascii(type))
                    .putLong(contentLength + 16)
                    .array();
        }
        return ByteBuffer.allocate(8)
                .putInt((int) (contentLength + 8))
                .put(ascii(type))
                .array();
    }

    private static byte[] trimmed(ByteBuffer buffer) {
        return Arrays.copyOf(buffer.array(), buffer.position());
    }

    private static List<byte[]> samples(long seed, int count, int minBytes, int maxBytes) {
        Random random = new Random(seed);
        List<byte[]> samples = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            samples.add(bytes(random, minBytes + random.nextInt(maxBytes - minBytes)));
        }
        return samples;
    }

    private static byte[] bytes(Random random, int length) {
        byte[] bytes = new byte[length];
        random.nextBytes(bytes);
        return bytes;
    }

    /** mdat 的内容：各轨道的块轮流存放；有元数据轨时，第一轮之后另放一块不属于任何轨道的坐标串。 */
    private final class MediaData {

        private final List<List<Long>> offsets = new ArrayList<>();
        private final List<byte[]> contents = new ArrayList<>();
        private final List<long[]> mediaSamples = new ArrayList<>();
        private final List<long[]> planted = new ArrayList<>();
        private long length;

        MediaData(List<Track> tracks) {
            int rounds = 0;
            for (Track track : tracks) {
                offsets.add(new ArrayList<>());
                rounds = Math.max(rounds, Math.ceilDiv(track.samples.size(), track.samplesPerChunk));
            }
            for (int round = 0; round < rounds; round++) {
                for (int i = 0; i < tracks.size(); i++) {
                    Track track = tracks.get(i);
                    int first = round * track.samplesPerChunk;
                    if (first >= track.samples.size()) {
                        continue;
                    }
                    offsets.get(i).add(length);
                    int last = Math.min(first + track.samplesPerChunk, track.samples.size());
                    for (int sample = first; sample < last; sample++) {
                        add(track.samples.get(sample), !track.handler.equals("meta"));
                    }
                }
                if (round == 0 && hasLocationTrack) {
                    add(ascii(GPS + "-orphan"), false);
                }
            }
        }

        private void add(byte[] content, boolean isMedia) {
            contents.add(content);
            (isMedia ? mediaSamples : planted).add(new long[] {length, length + content.length});
            length += content.length;
        }

        long[] offsets(int track, long base) {
            return offsets.get(track).stream()
                    .mapToLong(offset -> offset + base)
                    .toArray();
        }

        void writeTo(OutputStream out) throws IOException {
            for (byte[] content : contents) {
                out.write(content);
            }
        }

        Layout layout(long base) {
            return new Layout(shift(mediaSamples, base), shift(planted, base));
        }

        private static List<long[]> shift(List<long[]> ranges, long base) {
            return ranges.stream()
                    .map(range -> new long[] {range[0] + base, range[1] + base})
                    .toList();
        }
    }
}
