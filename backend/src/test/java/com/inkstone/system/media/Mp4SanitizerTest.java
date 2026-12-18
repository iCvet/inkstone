package com.inkstone.system.media;

import static com.inkstone.support.MediaSamples.ascii;
import static com.inkstone.support.MediaSamples.box;
import static com.inkstone.support.MediaSamples.concat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.inkstone.support.Mp4Builder;
import com.inkstone.support.Mp4Builder.Track;
import com.inkstone.support.Mp4Parts;
import com.inkstone.support.PrivacySamples;
import com.inkstone.system.domain.MediaInfo;
import com.inkstone.system.domain.MediaResult;
import com.inkstone.system.domain.MediaResult.Status;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** mp4 去除隐私信息（api/system.md 4.5 第 6、7 条，REQ-008-AC12）。 */
class Mp4SanitizerTest {

    private static final String VIDEO_STBL = "moov/trak:1/mdia/minf/stbl";
    private static final String AUDIO_STBL = "moov/trak:2/mdia/minf/stbl";
    /** 旋转 90°、平移量为高度 360 的矩阵。 */
    private static final String ROTATED_90 = String.join(
            "",
            "00000000",
            "00010000",
            "00000000",
            "ffff0000",
            "00000000",
            "00000000",
            "01680000",
            "00000000",
            "40000000");

    @TempDir
    Path dir;

    static Stream<Arguments> plantedVideos() {
        return Stream.of(
                Arguments.of("V1", Mp4Builder.v1()),
                Arguments.of("V1b moov 在后", Mp4Builder.v1().movieLast()),
                Arguments.of("V2 iPhone 键值表", Mp4Builder.v2()),
                Arguments.of("V3 元数据轨", Mp4Builder.v3()),
                Arguments.of("V3 moov 在后", Mp4Builder.v3().movieLast()),
                Arguments.of("co64", Mp4Builder.v3().largeOffsets()),
                Arguments.of("64 位盒长", Mp4Builder.v3().largeSizes()),
                Arguments.of("64 位盒长 moov 在后", Mp4Builder.v3().largeSizes().movieLast()),
                Arguments.of("时间字段版本 1", Mp4Builder.v3().version1()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("plantedVideos")
    @DisplayName("REQ-008-AC12 ①②③④ 只剩白名单中的盒，时间与厂商、名称字段为 0；音视频样本逐字节相同，文件长度、旋转、时长与显示宽高不变")
    void sanitizesPlantedVideo(String name, Mp4Builder sample) throws IOException {
        byte[] upload = sample.build();
        byte[] saved = sanitize(upload);

        assertThat(saved).hasSameSizeAs(upload);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, upload);
        assertThat(Mp4Parts.invariants(saved)).isEqualTo(Mp4Parts.invariants(upload));
        assertThat(Mp4Parts.videoMatrix(saved)).isEqualTo(ROTATED_90);
        assertThat(inspect(saved)).isEqualTo(new MediaInfo(360, 640, 3));
        assertThat(Mp4Parts.tracks(saved)).extracting(Mp4Parts.Track::handler).containsExactly("vide", "soun");
        // 整个文件中搜索，包括元数据轨的样本位置与样本之间的无主数据块
        assertThat(text(saved)).doesNotContain(Mp4Builder.GPS).doesNotContain(PrivacySamples.PLANT);
    }

    @Test
    @DisplayName("植入的内容确实在上传的文件中，并且是可读的结构（对照）")
    void plantsArePresentBeforeSanitizing() {
        byte[] upload = Mp4Builder.v3().build();
        assertThat(text(upload)).contains(Mp4Builder.GPS + "#0", Mp4Builder.GPS + "-orphan", "-xyz+31.2304+121.4737/");
        assertThat(text(Mp4Builder.v2().build())).contains("com.apple.quicktime.location.ISO6709", "-iso6709+31.2304");
        assertThat(Mp4Parts.tracks(upload)).extracting(Mp4Parts.Track::handler).containsExactly("vide", "soun", "meta");
        assertThat(Mp4Parts.invariants(upload)).hasSize(3);
    }

    @Test
    @DisplayName("没有隐私信息的文件改写后逐字节不变")
    void keepsCleanVideo() throws IOException {
        byte[] upload = Mp4Builder.synthetic(640, 360, 3000).build();
        assertThat(sanitize(upload)).isEqualTo(upload);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"meta", "tmcd", "text", "sbtl", "subt"})
    @DisplayName("视频、音频以外的轨道（定时元数据、时间码、字幕）整轨清除，样本数据清零")
    void clearsOtherTracks(String handler) throws IOException {
        byte[] upload = Mp4Builder.v3().build();
        // 处理类型在 hdlr 内容的第 8～11 字节
        int hdlr = Mp4Parts.offsetOf(upload, "moov/trak:3/mdia/hdlr");
        System.arraycopy(ascii(handler), 0, upload, hdlr + 16, 4);

        byte[] saved = sanitize(upload);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, upload);
        assertThat(Mp4Parts.tracks(saved)).extracting(Mp4Parts.Track::handler).containsExactly("vide", "soun");
        assertThat(text(saved)).doesNotContain(Mp4Builder.GPS).doesNotContain(PrivacySamples.PLANT);
    }

    @Test
    @DisplayName("恶意构造：元数据轨的块偏移指向视频数据 → 视频不变，元数据轨的样本与坐标块仍被清除")
    void locationTrackPointingAtVideo() throws IOException {
        byte[] upload = Mp4Builder.v1().locationPointingAtVideo().build();
        byte[] saved = sanitize(upload);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, upload);
        assertThat(text(saved)).doesNotContain(Mp4Builder.GPS);
    }

    @Test
    @DisplayName("无主数据跨多个 64KB 整块、起止不对齐，紧邻保留的视频样本与保留的 moov：区域全部为 0，边界之外逐字节不变")
    void clearsOrphanDataAcrossWholeBlocks() throws IOException {
        byte[] video = Mp4Builder.v1().movieLast().build();
        int mdat = Mp4Parts.offsetOf(video, "mdat");
        int moov = Mp4Parts.offsetOf(video, "moov");
        // 先插在 moov 之前（mdat 末尾），再插在 mdat 盒头之后；后一次使前一块整体后移
        int length = 200_003;
        byte[] upload = withOrphan(withOrphan(video, moov, length), mdat + 8, length);
        int[][] orphans = {{mdat + 8, mdat + 8 + length}, {moov + length, moov + 2 * length}};
        assertThat(ByteBuffer.wrap(upload).getInt(chunkOffset(upload, VIDEO_STBL)))
                .as("第一块无主数据之后紧接视频的第一个样本")
                .isEqualTo(orphans[0][1]);
        assertThat(Mp4Parts.offsetOf(upload, "moov")).isEqualTo(orphans[1][1]);

        byte[] saved = sanitize(upload);

        assertThat(saved).hasSameSizeAs(upload);
        for (int[] orphan : orphans) {
            // 起点不对齐，且至少覆盖 2 个对齐的 64KB 整块
            assertThat(orphan[0] % 65_536).isNotZero();
            assertThat(orphan[1] / 65_536 - (orphan[0] + 65_535) / 65_536).isGreaterThanOrEqualTo(2);
            assertThat(Arrays.copyOfRange(saved, orphan[0], orphan[1])).containsOnly(0);
        }
        assertThat(Arrays.copyOfRange(saved, mdat, orphans[0][0]))
                .as("mdat 盒头")
                .isEqualTo(Arrays.copyOfRange(upload, mdat, orphans[0][0]));
        assertThat(Arrays.copyOfRange(saved, orphans[0][1], orphans[0][1] + 64))
                .as("视频的第一个样本开头")
                .isEqualTo(Arrays.copyOfRange(upload, orphans[0][1], orphans[0][1] + 64));
        assertThat(Arrays.copyOfRange(saved, orphans[1][1], orphans[1][1] + 8))
                .as("moov 盒头")
                .isEqualTo(Arrays.copyOfRange(upload, orphans[1][1], orphans[1][1] + 8));
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, upload);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("emptyTracks")
    @DisplayName("非分片文件中的空轨道（没有块或没有样本）：接受，轨道保留，原来的样本数据不再属于任何音视频样本而被清零")
    void acceptsEmptyTrack(String name, Consumer<byte[]> empty) throws IOException {
        byte[] upload = Mp4Builder.v1().build();
        empty.accept(upload);

        byte[] saved = sanitize(upload);

        assertThat(saved).hasSameSizeAs(upload);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, upload);
        assertThat(Mp4Parts.tracks(saved)).extracting(Mp4Parts.Track::handler).containsExactly("vide", "soun");
        assertThat(Mp4Parts.tracks(saved).get(1).samples()).isEmpty();
        assertThat(Mp4Parts.tracks(Mp4Builder.v1().build()).get(1).samples())
                .allSatisfy(sample -> assertThat(text(saved)).doesNotContain(text(sample)));
    }

    static Stream<Arguments> emptyTracks() {
        return Stream.of(
                Arguments.of("没有块也没有样本", (Consumer<byte[]>) mp4 -> {
                    clearCount(mp4, AUDIO_STBL + "/stco", 12);
                    clearCount(mp4, AUDIO_STBL + "/stsc", 12);
                    clearCount(mp4, AUDIO_STBL + "/stsz", 16);
                }),
                Arguments.of("有样本、没有块", (Consumer<byte[]>) mp4 -> {
                    clearCount(mp4, AUDIO_STBL + "/stco", 12);
                    clearCount(mp4, AUDIO_STBL + "/stsc", 12);
                }),
                Arguments.of("有块、没有样本", (Consumer<byte[]>) mp4 -> clearCount(mp4, AUDIO_STBL + "/stsz", 16)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("zeroLengthChunkOffsets")
    @DisplayName("长度为 0 的块忽略，偏移指向哪里都不检查（api/system.md 4.5 第 6 条 (d)）；其余样本不变")
    void ignoresZeroLengthChunk(String name, ToIntFunction<byte[]> offset) throws IOException {
        byte[] upload = Mp4Builder.v1().build();
        // 视频每块 2 个样本：第 2 块（第 3、4 个样本）的样本大小改为 0
        int stsz = Mp4Parts.offsetOf(upload, VIDEO_STBL + "/stsz");
        putInt(upload, stsz + 20 + 8, 0);
        putInt(upload, stsz + 20 + 12, 0);
        putInt(upload, chunkOffset(upload, VIDEO_STBL) + 4, offset.applyAsInt(upload));

        byte[] saved = sanitize(upload);

        assertThat(saved).hasSameSizeAs(upload);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, upload);
        assertThat(Mp4Parts.tracks(saved).getFirst().samples())
                .extracting(sample -> sample.length)
                .endsWith(0, 0);
    }

    static Stream<Arguments> zeroLengthChunkOffsets() {
        return Stream.of(
                Arguments.of("偏移超出文件", (ToIntFunction<byte[]>) mp4 -> -16),
                Arguments.of("偏移指向 moov", (ToIntFunction<byte[]>) mp4 -> Mp4Parts.offsetOf(mp4, "moov")),
                Arguments.of("偏移落在 mdat 盒头内", (ToIntFunction<byte[]>) mp4 -> Mp4Parts.offsetOf(mp4, "mdat") + 4));
    }

    @Test
    @DisplayName("音视频块在 mdat 中重叠或共用：取并集，样本不变")
    void keepsOverlappingMediaChunks() throws IOException {
        byte[] upload = Mp4Builder.v3().build();
        // 音频的第一个块改为与视频的第一个块相同
        int videoChunk = ByteBuffer.wrap(upload).getInt(Mp4Parts.offsetOf(upload, VIDEO_STBL + "/stco") + 16);
        putInt(upload, Mp4Parts.offsetOf(upload, AUDIO_STBL + "/stco") + 16, videoChunk);

        byte[] saved = sanitize(upload);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, upload);
    }

    @Test
    @DisplayName("统一样本大小的 PCM 音频：样本大小 ≥ 声道数 × 位深 ÷ 8 时接受；块内样本数超过样本总数时只计到总数")
    void acceptsConsistentPcm() throws IOException {
        byte[] upload = pcm(4, 5).build();
        // 最后一块声明 4 个样本，实际只剩 1 个；按声明计算会越过 mdat 末尾
        putInt(upload, Mp4Parts.offsetOf(upload, "moov/trak:3/mdia/minf/stbl/stsc") + 32, 4);
        byte[] saved = sanitize(upload);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, upload);
    }

    @Test
    @DisplayName("stsd 版本为 1 时音频条目可为版本 1")
    void acceptsVersion1AudioEntryInVersion1Stsd() throws IOException {
        byte[] upload = Mp4Builder.v1().build();
        int stsd = Mp4Parts.offsetOf(upload, AUDIO_STBL + "/stsd");
        upload[stsd + 8] = 1;
        putShort(upload, stsd + 16 + 16, 1);
        Mp4Parts.assertSanitized(sanitize(upload));
    }

    @Test
    @DisplayName("分片 mp4 只有音视频轨：盒按白名单处理，mdat 不改")
    void sanitizesFragmentedVideo() throws IOException {
        byte[] upload = fragmented(Mp4Builder.v1());
        byte[] saved = sanitize(upload);
        Mp4Parts.assertSanitized(saved);
        int mdat = Mp4Parts.offsetOf(upload, "mdat");
        assertThat(Arrays.copyOfRange(saved, mdat, saved.length))
                .isEqualTo(Arrays.copyOfRange(upload, mdat, upload.length));
        assertThat(text(Arrays.copyOf(saved, mdat))).doesNotContain(PrivacySamples.PLANT);
    }

    static Stream<Arguments> corruptedVideos() {
        return Stream.of(
                // TC-918 的 11 种
                corrupted("mdat 盒长为 0", Mp4Builder.v1(), mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, "mdat"), 0)),
                corrupted("盒长小于盒头", Mp4Builder.v1(), mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, "moov/mvhd"), 7)),
                corrupted("盒长超出上级盒", Mp4Builder.v1(), mp4 -> {
                    int tkhd = Mp4Parts.offsetOf(mp4, "moov/trak:1/tkhd");
                    putInt(mp4, tkhd, ByteBuffer.wrap(mp4).getInt(Mp4Parts.offsetOf(mp4, "moov/trak:1")));
                }),
                corruptedBytes("上级盒末尾剩余 1～7 字节", () -> {
                    byte[] mp4 = Mp4Builder.v1().movieLast().build();
                    byte[] longer = concat(mp4, new byte[3]);
                    int moov = Mp4Parts.offsetOf(mp4, "moov");
                    putInt(longer, moov, mp4.length - moov + 3);
                    return longer;
                }),
                corrupted("缺少 moov", Mp4Builder.v1(), mp4 -> rename(mp4, "moov", "moox")),
                corruptedBytes("有两个 moov", () -> {
                    byte[] mp4 = Mp4Builder.v1().movieLast().build();
                    return concat(mp4, Arrays.copyOfRange(mp4, Mp4Parts.offsetOf(mp4, "moov"), mp4.length));
                }),
                corrupted("视频块偏移指向 mdat 之外", Mp4Builder.v1(), mp4 -> putInt(mp4, chunkOffset(mp4, VIDEO_STBL), 0)),
                corruptedBytes("分片 mp4 且 moov 中另有元数据轨", () -> fragmented(Mp4Builder.v3())),
                corruptedBytes("PCM 统一样本大小为 1", () -> pcm(1, 3).build()),
                corrupted("dref 条目的数据在外部文件", Mp4Builder.v1(), mp4 -> {
                    int dref = Mp4Parts.offsetOf(mp4, "moov/trak:1/mdia/minf/dinf/dref");
                    mp4[dref + 16 + 11] = 0;
                }),
                corruptedBytes(
                        "截去最后 10%",
                        () -> {
                            byte[] mp4 = Mp4Builder.v1().build();
                            return Arrays.copyOf(mp4, mp4.length * 9 / 10);
                        }),
                // 盒长
                corrupted(
                        "64 位盒长小于 16",
                        Mp4Builder.v1().largeSizes(),
                        mp4 -> putLong(mp4, Mp4Parts.offsetOf(mp4, "mdat") + 8, 15)),
                corrupted(
                        "64 位盒长超出文件",
                        Mp4Builder.v1().largeSizes(),
                        mp4 -> putLong(mp4, Mp4Parts.offsetOf(mp4, "mdat") + 8, Long.MAX_VALUE)),
                corrupted(
                        "64 位盒长为负数",
                        Mp4Builder.v1().largeSizes(),
                        mp4 -> putLong(mp4, Mp4Parts.offsetOf(mp4, "mdat") + 8, -8)),
                corruptedBytes(
                        "文件末尾只有 64 位盒头的一半",
                        () -> concat(Mp4Builder.v1().build(), new byte[] {0, 0, 0, 1, 'f', 'r', 'e', 'e', 0, 0})),
                corrupted(
                        "盒长为 0 的内层盒",
                        Mp4Builder.v1(),
                        mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, VIDEO_STBL + "/stsz"), 0)),
                // 必需的盒缺失或重复
                corrupted("轨道缺少 stsz", Mp4Builder.v1(), mp4 -> rename(mp4, VIDEO_STBL + "/stsz", "stsx")),
                corrupted("重复的 stco", Mp4Builder.v1(), mp4 -> rename(mp4, VIDEO_STBL + "/stss", "stco")),
                corrupted("stco 与 co64 同时存在", Mp4Builder.v1(), mp4 -> rename(mp4, VIDEO_STBL + "/stss", "co64")),
                corrupted("重复的 stbl", Mp4Builder.v1(), mp4 -> rename(mp4, "moov/trak:1/mdia/minf/vmhd", "stbl")),
                corrupted("重复的 stsc", Mp4Builder.v1(), mp4 -> rename(mp4, VIDEO_STBL + "/stss", "stsc")),
                corrupted("stz2 不支持", Mp4Builder.v1(), mp4 -> rename(mp4, VIDEO_STBL + "/stss", "stz2")),
                corrupted("没有 mvhd", Mp4Builder.v1(), mp4 -> rename(mp4, "moov/mvhd", "mvhx")),
                corrupted("将被清除的轨道缺少 hdlr", Mp4Builder.v3(), mp4 -> rename(mp4, "moov/trak:3/mdia/hdlr", "hdlx")),
                corrupted("轨道有两个 mdia", Mp4Builder.v1(), mp4 -> rename(mp4, "moov/trak:1/tkhd", "mdia")),
                corrupted("hdlr 短于处理类型", Mp4Builder.v1(), mp4 -> shrinkLastChild(mp4, "moov/trak:1/mdia/hdlr", 13)),
                // 字段
                corrupted("mvhd 版本 2", Mp4Builder.v1(), mp4 -> mp4[Mp4Parts.offsetOf(mp4, "moov/mvhd") + 8] = 2),
                corrupted("mdhd 内容短于时间字段", Mp4Builder.v1(), mp4 -> shrinkLastChild(mp4, "moov/trak:1/mdia/mdhd", 18)),
                corrupted(
                        "音频条目旧版本 1",
                        Mp4Builder.v1(),
                        mp4 -> putShort(mp4, Mp4Parts.offsetOf(mp4, AUDIO_STBL + "/stsd") + 16 + 16, 1)),
                corrupted(
                        "音频条目版本 2",
                        Mp4Builder.v1(),
                        mp4 -> putShort(mp4, Mp4Parts.offsetOf(mp4, AUDIO_STBL + "/stsd") + 16 + 16, 2)),
                corrupted(
                        "stsd 条目数多于内容",
                        Mp4Builder.v1(),
                        mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, VIDEO_STBL + "/stsd") + 12, 2)),
                corrupted("视频条目短于 86 字节", Mp4Builder.v1(), mp4 -> shrinkLastChild(mp4, VIDEO_STBL + "/stsd", 70)),
                // 采样表
                corrupted(
                        "stco 表项数超过盒长",
                        Mp4Builder.v1(),
                        mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, VIDEO_STBL + "/stco") + 12, 0x7FFF_FFFF)),
                corrupted(
                        "stsz 表项数超过盒长",
                        Mp4Builder.v1(),
                        mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, VIDEO_STBL + "/stsz") + 16, -1)),
                corrupted(
                        "stsc 表项数超过盒长",
                        Mp4Builder.v1(),
                        mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, AUDIO_STBL + "/stsc") + 12, 3)),
                corrupted("乘法溢出：统一样本大小 × 块内样本数", Mp4Builder.v1(), mp4 -> {
                    int stsz = Mp4Parts.offsetOf(mp4, VIDEO_STBL + "/stsz");
                    putInt(mp4, stsz + 12, -1);
                    putInt(mp4, stsz + 16, -1);
                    putInt(mp4, Mp4Parts.offsetOf(mp4, VIDEO_STBL + "/stsc") + 20, -1);
                }),
                corrupted(
                        "加法溢出：块偏移 + 长度",
                        Mp4Builder.v1().largeOffsets(),
                        mp4 -> putLong(mp4, chunkOffset(mp4, VIDEO_STBL), Long.MAX_VALUE - 10)),
                corrupted(
                        "co64 偏移为负数",
                        Mp4Builder.v1().largeOffsets(),
                        mp4 -> putLong(mp4, chunkOffset(mp4, VIDEO_STBL), -1)),
                corrupted(
                        "块越过 mdat 末尾",
                        Mp4Builder.v1().movieLast(),
                        mp4 -> putInt(mp4, chunkOffset(mp4, AUDIO_STBL), Mp4Parts.offsetOf(mp4, "moov") - 10)),
                corrupted("块偏移超出文件", Mp4Builder.v1(), mp4 -> putInt(mp4, chunkOffset(mp4, VIDEO_STBL), -1)),
                corrupted(
                        "块起点落在 mdat 盒头内",
                        Mp4Builder.v1(),
                        mp4 -> putInt(mp4, chunkOffset(mp4, VIDEO_STBL), Mp4Parts.offsetOf(mp4, "mdat") + 4)),
                corrupted(
                        "块起点落在 64 位 mdat 盒头内",
                        Mp4Builder.v1().largeSizes(),
                        mp4 -> putInt(mp4, chunkOffset(mp4, VIDEO_STBL), Mp4Parts.offsetOf(mp4, "mdat") + 12)),
                corrupted(
                        "stsc 首项的起始块不为 1",
                        Mp4Builder.v1(),
                        mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, AUDIO_STBL + "/stsc") + 16, 2)),
                corrupted(
                        "stsc 起始块不递增",
                        Mp4Builder.v1(),
                        mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, AUDIO_STBL + "/stsc") + 28, 1)),
                corrupted(
                        "stsc 每块样本数为 0",
                        Mp4Builder.v1(),
                        mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, AUDIO_STBL + "/stsc") + 32, 0)),
                corrupted(
                        "有样本和块但 stsc 为空",
                        Mp4Builder.v1(),
                        mp4 -> putInt(mp4, Mp4Parts.offsetOf(mp4, VIDEO_STBL + "/stsc") + 12, 0)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("corruptedVideos")
    @DisplayName("REQ-008-AC12 ⑥ 结构损坏或无法确认去除干净 → 26008，文件未被修改")
    void rejectsCorruptedVideo(String name, Supplier<byte[]> sample) throws IOException {
        byte[] upload = sample.get();
        Path file = Files.write(dir.resolve("content"), upload);
        assertThatExceptionOfType(MediaRejectedException.class)
                .isThrownBy(() -> Mp4Sanitizer.sanitize(file))
                .extracting(MediaRejectedException::result)
                .isEqualTo(MediaResult.corrupted());
        assertThat(file).hasBinaryContent(upload);
    }

    static Stream<Arguments> mutationBases() {
        return Stream.of(
                Arguments.of("V1", Mp4Builder.v1().build()),
                Arguments.of("V1b", Mp4Builder.v1().movieLast().largeOffsets().build()),
                Arguments.of("V2", Mp4Builder.v2().version1().build()),
                Arguments.of("V3", Mp4Builder.v3().largeSizes().build()),
                Arguments.of("分片", fragmented(Mp4Builder.v1())));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mutationBases")
    @DisplayName("随机截断与改字节（固定种子）：要么拒绝（26008，文件不变），要么成功且只剩白名单、长度不变，不抛出其他异常")
    void mutatedVideoIsRejectedOrClean(String name, byte[] base) throws IOException {
        Random random = new Random(20261217);
        int accepted = 0;
        for (int i = 0; i < 300; i++) {
            byte[] upload = Arrays.copyOf(base, i % 5 == 0 ? random.nextInt(base.length) : base.length);
            for (int flips = 1 + random.nextInt(3); flips > 0 && upload.length > 0; flips--) {
                upload[random.nextInt(upload.length)] = (byte) random.nextInt();
            }
            Path file = Files.write(dir.resolve("content"), upload);
            try {
                Mp4Sanitizer.sanitize(file);
            } catch (MediaRejectedException e) {
                assertThat(e.result().status()).isEqualTo(Status.CORRUPTED);
                assertThat(file).hasBinaryContent(upload);
                continue;
            }
            byte[] saved = Files.readAllBytes(file);
            assertThat(saved).as("mutation %d", i).hasSameSizeAs(upload);
            Mp4Parts.assertSanitized(saved);
            accepted++;
        }
        // 多数改动落在样本数据中，仍可接受；用例同时覆盖两种结局
        assertThat(accepted).isBetween(1, 299);
    }

    @Test
    @Timeout(20)
    @DisplayName("大量小块与空隙：耗时与块数成线性，样本之间的字节全部清零")
    void handlesManyChunksLinearly() throws IOException {
        int chunks = 1_000_000;
        Path file = dir.resolve("content");
        Mp4Builder.manyChunks(file, chunks);
        Mp4Sanitizer.sanitize(file);

        byte[] saved = Files.readAllBytes(file);
        int mdat = saved.length - 2 * chunks;
        for (int i = 0; i < 2 * chunks; i++) {
            assertThat(saved[mdat + i]).isEqualTo(i % 2 == 0 ? (byte) 0x55 : 0);
        }
    }

    @Test
    @Timeout(20)
    @DisplayName("大量顶层盒与大量轨道：很快处理完")
    void handlesManyBoxes() throws IOException {
        byte[] video = Mp4Builder.synthetic(64, 64, 1000).movieLast().build();
        byte[] empties = new byte[8 * 1_000_000];
        for (int i = 0; i < empties.length; i += 8) {
            System.arraycopy(box("skip", new byte[0]), 0, empties, i, 8);
        }
        byte[] saved = sanitize(concat(video, empties));
        assertThat(text(Arrays.copyOfRange(saved, video.length, video.length + 16)))
                .isEqualTo("\0\0\0\bfree\0\0\0\bfree");

        // moov 在后：加入轨道不移动 mdat，块偏移仍然有效
        int moov = Mp4Parts.offsetOf(video, "moov");
        int audio = Mp4Parts.offsetOf(video, "moov/trak:2");
        byte[] trak =
                Arrays.copyOfRange(video, audio, audio + ByteBuffer.wrap(video).getInt(audio));
        byte[] traks = concat(Collections.nCopies(20_000, trak).toArray(byte[][]::new));
        byte[] movie = box("moov", concat(Arrays.copyOfRange(video, moov + 8, video.length), traks));
        byte[] upload = concat(Arrays.copyOf(video, moov), movie);
        assertThat(sanitize(upload)).isEqualTo(upload);
    }

    private byte[] sanitize(byte[] upload) throws IOException {
        Path file = Files.write(dir.resolve("content"), upload);
        Mp4Sanitizer.sanitize(file);
        return Files.readAllBytes(file);
    }

    private MediaInfo inspect(byte[] mp4) throws IOException {
        return Mp4Inspector.inspect(Files.write(dir.resolve("inspect"), mp4));
    }

    /** 单声道 16 位 PCM 音频轨：统一样本大小 {@code sampleSize}，{@code samples} 个样本、每块 4 个（最后一块的样本数按 stsc 多于实际）。 */
    private static Mp4Builder pcm(int sampleSize, int samples) {
        byte[] sample = new byte[sampleSize];
        Arrays.fill(sample, (byte) 0x33);
        return Mp4Builder.synthetic(640, 360, 3000)
                .planted()
                .track(new Track(
                        "soun",
                        Mp4Builder.audioEntry("sowt", 0, 2, 16, 48_000),
                        Collections.nCopies(samples, sample),
                        1000,
                        3000,
                        4,
                        0,
                        0,
                        sampleSize,
                        null));
    }

    /**
     * 分片 mp4：以 {@code sample} 的 moov 为基础另加 mvex，之后是一个 moof（含一个不在白名单中的 saiz）与 mdat（含样本与一块无主数据）。
     */
    private static byte[] fragmented(Mp4Builder sample) {
        byte[] mp4 = sample.build();
        int moov = Mp4Parts.offsetOf(mp4, "moov");
        int moovEnd = moov + ByteBuffer.wrap(mp4).getInt(moov);
        byte[] movie = box(
                "moov",
                concat(
                        Arrays.copyOfRange(mp4, moov + 8, moovEnd),
                        box(
                                "mvex",
                                box(
                                        "trex",
                                        ByteBuffer.allocate(24)
                                                .putInt(0)
                                                .putInt(1)
                                                .putInt(1)
                                                .array()))));
        byte[] fragment = box(
                "moof",
                concat(
                        box("mfhd", new byte[] {0, 0, 0, 0, 0, 0, 0, 1}),
                        box(
                                "traf",
                                concat(
                                        box("tfhd", new byte[] {0, 2, 0, 0, 0, 0, 0, 1}),
                                        box("trun", new byte[] {0, 0, 2, 0, 0, 0, 0, 1, 0, 0, 0, 16}),
                                        box("saiz", ascii(PrivacySamples.PLANT + "-saiz")))),
                        box("pssh", ascii(PrivacySamples.PLANT + "-pssh"))));
        byte[] data = box("mdat", concat(new byte[16], ascii("orphan " + PrivacySamples.PLANT)));
        return concat(Arrays.copyOf(mp4, moov), movie, fragment, data);
    }

    private static Arguments corrupted(String name, Mp4Builder sample, Consumer<byte[]> damage) {
        return corruptedBytes(name, () -> {
            byte[] mp4 = sample.build();
            damage.accept(mp4);
            return mp4;
        });
    }

    private static Arguments corruptedBytes(String name, Supplier<byte[]> sample) {
        return Arguments.of(name, sample);
    }

    private static int chunkOffset(byte[] mp4, String stbl) {
        boolean isLarge = new String(mp4, StandardCharsets.ISO_8859_1).contains("co64");
        return Mp4Parts.offsetOf(mp4, stbl + (isLarge ? "/co64" : "/stco")) + 16;
    }

    /** 表项数（位于盒起点之后 {@code at} 字节）改为 0；表项的字节留在盒中。 */
    private static void clearCount(byte[] mp4, String path, int at) {
        putInt(mp4, Mp4Parts.offsetOf(mp4, path) + at, 0);
    }

    /**
     * 在唯一的 mdat 中 {@code at} 处插入 {@code length} 字节不属于任何样本的数据（可识别的文字），mdat 长度与不小于 {@code at} 的块偏移相应增加。
     */
    private static byte[] withOrphan(byte[] mp4, int at, int length) {
        byte[] result = mp4.clone();
        // 位置都在未改动的原文件上查找
        int mdat = Mp4Parts.offsetOf(mp4, "mdat");
        putInt(result, mdat, ByteBuffer.wrap(result).getInt(mdat) + length);
        for (int trak = 1; trak <= Mp4Parts.tracks(mp4).size(); trak++) {
            int stco = Mp4Parts.offsetOf(mp4, "moov/trak:" + trak + "/mdia/minf/stbl/stco");
            int count = ByteBuffer.wrap(result).getInt(stco + 12);
            for (int entry = stco + 16; entry < stco + 16 + 4 * count; entry += 4) {
                int offset = ByteBuffer.wrap(result).getInt(entry);
                if (offset >= at) {
                    putInt(result, entry, offset + length);
                }
            }
        }
        byte[] orphan = new byte[length];
        byte[] text = ascii(PrivacySamples.PLANT + "-orphan ");
        for (int i = 0; i < length; i++) {
            orphan[i] = text[i % text.length];
        }
        return concat(Arrays.copyOf(result, at), orphan, Arrays.copyOfRange(result, at, result.length));
    }

    private static void rename(byte[] mp4, String path, String type) {
        System.arraycopy(ascii(type), 0, mp4, Mp4Parts.offsetOf(mp4, path) + 4, 4);
    }

    /**
     * 把盒长改短为 {@code length}，空出的字节作为一个 free 盒补在其后（上级盒长度不变）。{@code length} 须比原长度至少短 8 字节。
     */
    private static void shrinkLastChild(byte[] mp4, String path, int length) {
        int start = Mp4Parts.offsetOf(mp4, path);
        if (path.endsWith("/stsd")) {
            // 第一个条目
            start += 16;
            putInt(mp4, start - 4, 1);
        }
        int original = ByteBuffer.wrap(mp4).getInt(start);
        putInt(mp4, start, length);
        putInt(mp4, start + length, original - length);
        System.arraycopy(ascii("free"), 0, mp4, start + length + 4, 4);
    }

    private static void putShort(byte[] mp4, int at, int value) {
        ByteBuffer.wrap(mp4).putShort(at, (short) value);
    }

    private static void putInt(byte[] mp4, int at, int value) {
        ByteBuffer.wrap(mp4).putInt(at, value);
    }

    private static void putLong(byte[] mp4, int at, long value) {
        ByteBuffer.wrap(mp4).putLong(at, value);
    }

    private static String text(byte[] content) {
        return new String(content, StandardCharsets.ISO_8859_1);
    }
}
