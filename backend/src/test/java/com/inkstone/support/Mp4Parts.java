package com.inkstone.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

/**
 * 按结构遍历 mp4：检查保存的文件只含 api/system.md 4.5 第 6 条白名单中的内容（NFR-021），按采样表取出音视频样本，读取不应改变的头部字段。与
 * 被测的改写程序各自独立实现。
 */
public final class Mp4Parts {

    private static final HexFormat HEX = HexFormat.of();

    private static final Set<String> TOP = Set.of("ftyp", "styp", "moov", "moof", "sidx", "mfra", "mdat");
    private static final Set<String> STBL = Set.of(
            "stsd", "stts", "ctts", "cslg", "stss", "stps", "stsh", "stsc", "stsz", "stco", "co64", "sdtp", "sbgp",
            "sgpd", "subs");
    private static final Set<String> TRAF = Set.of("tfhd", "tfdt", "trun", "sdtp", "sbgp", "sgpd", "subs");
    private static final Set<String> VIDEO_ENTRY = Set.of(
            "avcC", "hvcC", "vpcC", "av1C", "dvcC", "dvvC", "dvwC", "esds", "colr", "pasp", "clap", "fiel", "btrt",
            "mdcv", "clli", "amve", "SmDm", "CoLL");
    private static final Set<String> AUDIO_ENTRY =
            Set.of("esds", "dOps", "dfLa", "dac3", "dec3", "btrt", "chnl", "chan", "srat");

    private Mp4Parts() {}

    /** 一个盒，{@code end} 为盒末尾（不含）。 */
    public record Box(String type, int start, int headerBytes, int end) {

        public int contentStart() {
            return start + headerBytes;
        }
    }

    /** 一条轨道的处理类型与各样本。 */
    public record Track(String handler, List<byte[]> samples) {}

    /**
     * 只剩白名单中的盒，其余为内容全 0 的 {@code free}；时间、厂商代码、名称等字段为 0；只有视频与音频轨；没有 moof 时 mdat 中样本之外的字节为
     * 0；音视频样本之外搜不到植入的文字。
     */
    public static void assertSanitized(byte[] mp4) {
        ByteBuffer in = ByteBuffer.wrap(mp4);
        List<Box> top = children(in, 0, mp4.length);
        boolean isFragmented = top.stream().anyMatch(box -> box.type.equals("moof"));
        List<int[]> media = isFragmented ? List.of() : mediaRanges(in);
        for (Box box : top) {
            switch (box.type) {
                case "moov" -> checkMovie(in, box);
                case "moof" ->
                    checkChildren(in, box, Set.of("mfhd", "traf"), child -> {
                        if (child.type.equals("traf")) {
                            checkChildren(in, child, TRAF, null);
                        }
                    });
                case "mdat" -> {
                    if (!isFragmented) {
                        assertZeroOutside(mp4, box, media);
                    }
                }
                default -> assertKeptOrCleared(in, box, TOP);
            }
        }
        byte[] withoutMedia = mp4.clone();
        for (int[] range : media) {
            Arrays.fill(withoutMedia, range[0], range[1], (byte) 0);
        }
        // 分片 mp4 不改 mdat（api/system.md 4.5 第 8 条已知限制）
        top.stream()
                .filter(box -> isFragmented && box.type.equals("mdat"))
                .forEach(box -> Arrays.fill(withoutMedia, box.contentStart(), box.end, (byte) 0));
        assertThat(new String(withoutMedia, StandardCharsets.ISO_8859_1)).doesNotContain(PrivacySamples.PLANT);
    }

    /** 各条轨道（顺序同文件）的样本，元数据轨同样取出。 */
    public static List<Track> tracks(byte[] mp4) {
        ByteBuffer in = ByteBuffer.wrap(mp4);
        List<Track> tracks = new ArrayList<>();
        for (Box trak : traks(in)) {
            Box stbl = find(in, trak, "mdia", "minf", "stbl");
            List<byte[]> samples = new ArrayList<>();
            for (int[] range : sampleRanges(in, stbl)) {
                samples.add(Arrays.copyOfRange(mp4, range[0], range[1]));
            }
            tracks.add(new Track(handlerOf(in, trak), samples));
        }
        return tracks;
    }

    /** 视频、音频轨的样本，与上传文件中的逐字节比较。 */
    public static List<Track> mediaTracks(byte[] mp4) {
        return tracks(mp4).stream()
                .filter(track -> track.handler.equals("vide") || track.handler.equals("soun"))
                .toList();
    }

    public static void assertSameMedia(byte[] saved, byte[] uploaded) {
        List<Track> expected = mediaTracks(uploaded);
        List<Track> actual = mediaTracks(saved);
        assertThat(actual).hasSameSizeAs(expected);
        for (int i = 0; i < expected.size(); i++) {
            assertThat(actual.get(i).handler).isEqualTo(expected.get(i).handler);
            assertThat(actual.get(i).samples)
                    .as("samples of track %d", i + 1)
                    .hasSameSizeAs(expected.get(i).samples)
                    .zipSatisfy(expected.get(i).samples, (a, e) -> assertThat(a).isEqualTo(e));
        }
    }

    /**
     * 不随改写变化的字段：mvhd 与各音视频轨 tkhd、mdhd 中时间之后的全部字段（时长、时间刻度、矩阵、宽高、语言等），十六进制。
     */
    public static List<String> invariants(byte[] mp4) {
        ByteBuffer in = ByteBuffer.wrap(mp4);
        Box moov = only(in, children(in, 0, mp4.length), "moov");
        List<String> fields = new ArrayList<>();
        fields.add(afterTimes(in, only(in, children(in, moov), "mvhd")));
        for (Box trak : traks(in)) {
            String handler = handlerOf(in, trak);
            if (handler.equals("vide") || handler.equals("soun")) {
                fields.add(handler + " " + afterTimes(in, only(in, children(in, trak), "tkhd")) + " "
                        + afterTimes(in, find(in, trak, "mdia", "mdhd")));
            }
        }
        return fields;
    }

    /** 视频轨 tkhd 的矩阵（9 个 32 位数，十六进制）。 */
    public static String videoMatrix(byte[] mp4) {
        ByteBuffer in = ByteBuffer.wrap(mp4);
        for (Box trak : traks(in)) {
            if (handlerOf(in, trak).equals("vide")) {
                Box tkhd = only(in, children(in, trak), "tkhd");
                int matrix = tkhd.contentStart() + (in.get(tkhd.contentStart()) == 1 ? 52 : 40);
                return HEX.formatHex(Arrays.copyOfRange(in.array(), matrix, matrix + 36));
            }
        }
        throw new AssertionError("no video track");
    }

    /**
     * 按路径找到盒的起点，如 {@code moov/trak:2/mdia/minf/stbl/stco}（{@code :n} 为同类型中的第 n 个，从 1 起）。
     */
    public static int offsetOf(byte[] mp4, String path) {
        ByteBuffer in = ByteBuffer.wrap(mp4);
        int start = 0;
        int end = mp4.length;
        Box found = null;
        for (String step : path.split("/")) {
            String[] parts = step.split(":");
            int index = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
            found = children(in, start, end).stream()
                    .filter(box -> box.type.equals(parts[0]))
                    .skip(index - 1L)
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("no " + step + " in " + path));
            start = found.contentStart();
            end = found.end;
        }
        return found.start;
    }

    private static void checkMovie(ByteBuffer in, Box moov) {
        checkChildren(in, moov, Set.of("mvhd", "trak", "mvex"), box -> {
            switch (box.type) {
                case "mvhd" -> assertTimesCleared(in, box);
                case "trak" -> checkTrack(in, box);
                default -> {}
            }
        });
    }

    private static void checkTrack(ByteBuffer in, Box trak) {
        String handler = handlerOf(in, trak);
        assertThat(handler).isIn("vide", "soun");
        checkChildren(in, trak, Set.of("tkhd", "edts", "mdia"), box -> {
            switch (box.type) {
                case "tkhd" -> assertTimesCleared(in, box);
                case "mdia" ->
                    checkChildren(in, box, Set.of("mdhd", "hdlr", "minf"), child -> {
                        switch (child.type) {
                            case "mdhd" -> assertTimesCleared(in, child);
                            case "hdlr" -> {
                                assertZero(in, child.contentStart() + 4, child.contentStart() + 8);
                                assertZero(in, child.contentStart() + 12, child.end);
                            }
                            case "minf" -> checkMediaInformation(in, child, handler);
                            default -> {}
                        }
                    });
                default -> {}
            }
        });
    }

    private static void checkMediaInformation(ByteBuffer in, Box minf, String handler) {
        checkChildren(in, minf, Set.of("vmhd", "smhd", "dinf", "stbl"), box -> {
            if (box.type.equals("dinf")) {
                checkChildren(in, box, Set.of("dref"), dref -> {
                    for (Box entry : children(in, dref.contentStart() + 8, dref.end)) {
                        assertThat(in.get(entry.contentStart() + 3) & 1).isOne();
                        assertZero(in, entry.contentStart() + 4, entry.end);
                    }
                });
            } else if (box.type.equals("stbl")) {
                checkChildren(in, box, STBL, child -> {
                    if (child.type.equals("stsd")) {
                        checkSampleDescriptions(in, child, handler);
                    }
                });
            }
        });
    }

    private static void checkSampleDescriptions(ByteBuffer in, Box stsd, String handler) {
        for (Box entry : children(in, stsd.contentStart() + 8, stsd.end)) {
            int start = entry.start;
            if (handler.equals("vide")) {
                assertZero(in, start + 16, start + 32);
                assertZero(in, start + 50, start + 82);
                children(in, start + 86, entry.end).forEach(child -> assertKeptOrCleared(in, child, VIDEO_ENTRY));
            } else {
                assertZero(in, start + 20, start + 24);
                children(in, start + 36, entry.end).forEach(child -> assertKeptOrCleared(in, child, AUDIO_ENTRY));
            }
        }
    }

    private interface Check {

        void check(Box box);
    }

    private static void checkChildren(ByteBuffer in, Box container, Set<String> kept, Check check) {
        for (Box box : children(in, container)) {
            assertKeptOrCleared(in, box, kept);
            if (check != null && kept.contains(box.type)) {
                check.check(box);
            }
        }
    }

    private static void assertKeptOrCleared(ByteBuffer in, Box box, Set<String> kept) {
        if (!kept.contains(box.type)) {
            assertThat(box.type).as("box at %d", box.start).isEqualTo("free");
            assertZero(in, box.contentStart(), box.end);
        }
    }

    private static void assertTimesCleared(ByteBuffer in, Box box) {
        int version = in.get(box.contentStart());
        assertZero(in, box.contentStart() + 4, box.contentStart() + (version == 1 ? 20 : 12));
    }

    private static String afterTimes(ByteBuffer in, Box box) {
        int version = in.get(box.contentStart());
        int from = box.contentStart() + (version == 1 ? 20 : 12);
        return HEX.formatHex(Arrays.copyOfRange(in.array(), from, box.end));
    }

    private static void assertZero(ByteBuffer in, int from, int to) {
        for (int i = from; i < to; i++) {
            assertThat(in.get(i)).as("byte at %d", i).isZero();
        }
    }

    private static void assertZeroOutside(byte[] mp4, Box mdat, List<int[]> media) {
        byte[] copy = Arrays.copyOfRange(mp4, mdat.contentStart(), mdat.end);
        for (int[] range : media) {
            int from = Math.max(range[0], mdat.contentStart()) - mdat.contentStart();
            int to = Math.min(range[1], mdat.end) - mdat.contentStart();
            if (from < to) {
                Arrays.fill(copy, from, to, (byte) 0);
            }
        }
        for (int i = 0; i < copy.length; i++) {
            assertThat(copy[i]).as("mdat byte at %d", mdat.contentStart() + i).isZero();
        }
    }

    private static List<int[]> mediaRanges(ByteBuffer in) {
        List<int[]> ranges = new ArrayList<>();
        for (Box trak : traks(in)) {
            String handler = handlerOf(in, trak);
            if (handler.equals("vide") || handler.equals("soun")) {
                ranges.addAll(sampleRanges(in, find(in, trak, "mdia", "minf", "stbl")));
            }
        }
        return ranges;
    }

    /** 每个样本的 [起点, 终点)：块从偏移起连续存放，块内样本数按 stsc，超过样本总数的不计。 */
    private static List<int[]> sampleRanges(ByteBuffer in, Box stbl) {
        List<Box> tables = children(in, stbl);
        Box stsc = only(in, tables, "stsc");
        Box stsz = only(in, tables, "stsz");
        boolean isLarge = tables.stream().anyMatch(box -> box.type.equals("co64"));
        Box offsets = only(in, tables, isLarge ? "co64" : "stco");
        int uniform = in.getInt(stsz.contentStart() + 4);
        int samples = in.getInt(stsz.contentStart() + 8);
        int chunks = in.getInt(offsets.contentStart() + 4);
        int entries = in.getInt(stsc.contentStart() + 4);
        List<int[]> ranges = new ArrayList<>();
        int sample = 0;
        for (int chunk = 1; chunk <= chunks && sample < samples; chunk++) {
            long perChunk = 0;
            for (int e = 0; e < entries; e++) {
                int entry = stsc.contentStart() + 8 + 12 * e;
                if (Integer.toUnsignedLong(in.getInt(entry)) <= chunk) {
                    perChunk = Integer.toUnsignedLong(in.getInt(entry + 4));
                }
            }
            long position = isLarge
                    ? in.getLong(offsets.contentStart() + 8 + 8 * (chunk - 1))
                    : Integer.toUnsignedLong(in.getInt(offsets.contentStart() + 8 + 4 * (chunk - 1)));
            for (int i = 0; i < perChunk && sample < samples; i++, sample++) {
                int size = uniform != 0 ? uniform : in.getInt(stsz.contentStart() + 12 + 4 * sample);
                // 长度为 0 的样本不占字节，偏移可以指向任何位置
                int start = size == 0 ? 0 : (int) position;
                ranges.add(new int[] {start, start + size});
                position += size;
            }
        }
        return ranges;
    }

    private static List<Box> traks(ByteBuffer in) {
        Box moov = only(in, children(in, 0, in.limit()), "moov");
        return children(in, moov).stream()
                .filter(box -> box.type.equals("trak"))
                .toList();
    }

    private static String handlerOf(ByteBuffer in, Box trak) {
        Box hdlr = find(in, trak, "mdia", "hdlr");
        return fourCc(in, hdlr.contentStart() + 8);
    }

    private static Box find(ByteBuffer in, Box container, String... path) {
        Box box = container;
        for (String type : path) {
            box = only(in, children(in, box), type);
        }
        return box;
    }

    private static Box only(ByteBuffer in, List<Box> boxes, String type) {
        List<Box> found = boxes.stream().filter(box -> box.type.equals(type)).toList();
        assertThat(found).as(type).hasSize(1);
        return found.getFirst();
    }

    private static List<Box> children(ByteBuffer in, Box container) {
        return children(in, container.contentStart(), container.end);
    }

    /** 首尾相接、正好到 {@code end} 的盒。 */
    public static List<Box> children(ByteBuffer in, int start, int end) {
        List<Box> boxes = new ArrayList<>();
        for (int position = start; position < end; ) {
            long size = Integer.toUnsignedLong(in.getInt(position));
            int header = 8;
            if (size == 1) {
                size = in.getLong(position + 8);
                header = 16;
            }
            assertThat(size).as("box size at %d", position).isBetween((long) header, (long) end - position);
            boxes.add(new Box(fourCc(in, position + 4), position, header, (int) (position + size)));
            position += (int) size;
        }
        return boxes;
    }

    private static String fourCc(ByteBuffer in, int position) {
        return new String(in.array(), position, 4, StandardCharsets.ISO_8859_1);
    }
}
