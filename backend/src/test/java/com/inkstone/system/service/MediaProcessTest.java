package com.inkstone.system.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.support.ImageParts;
import com.inkstone.support.ImagePixels;
import com.inkstone.support.MediaSamples;
import com.inkstone.support.Mp4Builder;
import com.inkstone.support.Mp4Parts;
import com.inkstone.support.Poll;
import com.inkstone.support.PrivacySamples;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaFiles;
import com.inkstone.system.domain.MediaInfo;
import com.inkstone.system.media.MediaWorker;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.support.GenericApplicationContext;

/** 上传处理子进程的各种结局（api/system.md 4.4「子进程的结局」表），全部启动真实的子进程。 */
@Timeout(60)
class MediaProcessTest {

    private static final Path JAVA = Path.of(System.getProperty("java.home"), "bin", "java");
    private static final Duration PATIENT = Duration.ofSeconds(30);
    private static final String SUBJECT = "BUYER 7, purpose=CS_IMAGE, type=PNG, bytes=100";

    private final Logger logger = (Logger) LoggerFactory.getLogger(MediaProcess.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @TempDir
    Path dir;

    private MediaFiles files;

    @BeforeEach
    void setUp() {
        files = new MediaFiles(dir);
        logs.start();
        logger.addAppender(logs);
        logger.setLevel(Level.DEBUG);
    }

    @AfterEach
    void tearDown() {
        logger.setLevel(null);
        logger.detachAppender(logs);
        assertNoChildProcess();
    }

    @Test
    @DisplayName("REQ-008-AC12 真实的视频：要保存的文件长度与上传相同、只剩白名单，音视频样本不变；返回按旋转的宽高与时长")
    void processesRealVideo() throws IOException {
        byte[] video = Mp4Builder.v3().build();
        assertThat(run(new MediaProcess(), FileType.MP4, video)).isEqualTo(new MediaInfo(360, 640, 3));
        byte[] saved = Files.readAllBytes(files.sanitized());
        assertThat(saved).hasSameSizeAs(video);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, video);
        assertThat(logs.list).isEmpty();
    }

    @Test
    @DisplayName("T-135 DoD 100MB 的视频在 20 秒与 512MB 内处理完：音视频样本不变，元数据轨样本与无主数据清零")
    void processesLargeVideo() throws IOException {
        Path original = dir.resolve("original.mp4");
        Mp4Builder.Layout layout = Mp4Builder.large(100L * 1024 * 1024 - 4096).writeTo(original);
        Files.copy(original, files.content());

        long start = System.nanoTime();
        assertThat(new MediaProcess().run(files, FileType.MP4, SUBJECT)).isEqualTo(new MediaInfo(1920, 1080, 170));
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(elapsed).isLessThan(Duration.ofSeconds(20));
        assertThat(Files.size(files.sanitized())).isEqualTo(Files.size(original));
        try (RandomAccessFile before = new RandomAccessFile(original.toFile(), "r");
                RandomAccessFile after = new RandomAccessFile(files.sanitized().toFile(), "r")) {
            for (long[] range : layout.mediaSamples()) {
                assertThat(read(after, range)).isEqualTo(read(before, range));
            }
            for (long[] range : layout.planted()) {
                assertThat(read(after, range)).containsOnly(0);
            }
        }
        assertThat(logs.list).isEmpty();
    }

    @Test
    @DisplayName("T-135 DoD 约 100MB、1600 万个块的采样表（最坏情形）在 20 秒与 512MB 内处理完，块之间的字节清零")
    void processesHugeSampleTable() throws IOException {
        int chunks = 16_000_000;
        Mp4Builder.manyChunks(files.content(), chunks);
        long size = Files.size(files.content());

        long start = System.nanoTime();
        assertThat(new MediaProcess().run(files, FileType.MP4, SUBJECT)).isEqualTo(new MediaInfo(64, 64, 1));
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(20));

        try (RandomAccessFile saved = new RandomAccessFile(files.sanitized().toFile(), "r")) {
            assertThat(saved.length()).isEqualTo(size);
            byte[] data = read(saved, new long[] {size - 2L * chunks, size});
            for (int i = 0; i < data.length; i++) {
                if (data[i] != (i % 2 == 0 ? (byte) 0x55 : 0)) {
                    throw new AssertionError("mdat byte " + i + " = " + data[i]);
                }
            }
        }
    }

    private static byte[] read(RandomAccessFile file, long[] range) throws IOException {
        byte[] data = new byte[Math.toIntExact(range[1] - range[0])];
        file.seek(range[0]);
        file.readFully(data);
        return data;
    }

    static Stream<Arguments> plantedImages() {
        byte[] jpeg = MediaSamples.jpeg(60, 40);
        byte[] png = MediaSamples.png(60, 40);
        return Stream.of(
                Arguments.of(FileType.JPEG, PrivacySamples.jpeg(jpeg, 6, ByteOrder.BIG_ENDIAN), 40, 60),
                Arguments.of(FileType.PNG, PrivacySamples.png(png, PrivacySamples.pngExif(6)), 40, 60),
                Arguments.of(FileType.WEBP, PrivacySamples.webp(PrivacySamples.lossyWebp(), 24, 16), 24, 16));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("plantedImages")
    @DisplayName("NFR-021 真实的图片：要保存的文件只剩白名单内容，像素不变；宽高与两张缩略图按显示方向（方向 6 为竖向）")
    void sanitizesImage(FileType type, byte[] upload, int width, int height) throws IOException {
        assertThat(run(new MediaProcess(), type, upload)).isEqualTo(new MediaInfo(width, height, null));
        byte[] sanitized = Files.readAllBytes(files.sanitized());
        ImageParts.assertOnlyWhitelisted(sanitized);
        ImagePixels.assertSame(sanitized, upload);
        for (Path thumbnail : List.of(files.largeThumbnail(), files.smallThumbnail())) {
            BufferedImage image = ImageIO.read(thumbnail.toFile());
            assertThat(List.of(image.getWidth(), image.getHeight())).containsExactly(width, height);
        }
        assertThat(logs.list).isEmpty();
    }

    @Test
    @DisplayName("内容不可用 → 26008、尺寸过大 → 26009 并带 data；只记 DEBUG")
    void rejectsUnusableContent() {
        MediaProcess process = new MediaProcess();
        assertError(process, FileType.PNG, MediaSamples.pngHeaderOnly(100, 100), ErrorCode.FILE_CORRUPTED);
        assertError(process, FileType.MP4, MediaSamples.mp4("isom", "soun", 0, 0, 60_000), ErrorCode.FILE_CORRUPTED);
        byte[] video = Mp4Builder.v3().build();
        assertError(process, FileType.MP4, Arrays.copyOf(video, video.length * 9 / 10), ErrorCode.FILE_CORRUPTED);
        assertThatExceptionOfType(BizException.class)
                .isThrownBy(() -> run(process, FileType.PNG, MediaSamples.pngHeaderOnly(12_000, 9_000)))
                .satisfies(e -> {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.FILE_IMAGE_TOO_LARGE);
                    assertThat(e.getData())
                            .isEqualTo(Map.of("suggested_side_px", 8200, "width", 12_000, "height", 9_000));
                });
        assertThat(files.sanitized()).doesNotExist();
        assertThat(logs.list).extracting(ILoggingEvent::getLevel).containsOnly(Level.DEBUG);
    }

    @Test
    @DisplayName("真实的解码器被恶意内容长期占住：到时限即强制结束 → 26008，WARN 含账号等信息")
    void endsStuckDecoder() {
        MediaProcess process = new MediaProcess(JAVA, MediaWorker.class.getName(), Duration.ofSeconds(3));
        long start = System.nanoTime();
        assertError(
                process, FileType.WEBP, MediaSamples.webpWithRepeatedImage(4000, 4000, 1000), ErrorCode.FILE_CORRUPTED);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isBetween(Duration.ofSeconds(3), Duration.ofSeconds(8));
        assertLogged(Level.WARN, "no result within PT3S, " + SUBJECT);
    }

    @Test
    @DisplayName("环境变量已清空（其中有密钥），临时目录为工作目录，堆不超过 512MB")
    void isolatesProcess() throws IOException {
        assertThat(runStub("require-isolation", "thumbnails", "sanitized", "result OK 8 8 0 0"))
                .isEqualTo(new MediaInfo(8, 8, null));
    }

    @Test
    @DisplayName("堆溢出（退出码 3）、被系统终止（退出码 137）→ 26008，记 WARN")
    void resourceLimits() {
        assertStubError(ErrorCode.FILE_CORRUPTED, "exhaust-heap");
        assertLogged(Level.WARN, "heap exhausted, " + SUBJECT);
        assertStubError(ErrorCode.FILE_CORRUPTED, "halt 137");
        assertLogged(Level.WARN, "container out of memory, " + SUBJECT);
    }

    @Test
    @DisplayName("其他退出码 → 26501，ERROR 含退出码与输出的前 20 行；输出不能伪造日志行，再多也不会阻塞子进程")
    void abnormalExit() {
        String[] commands = new String[40];
        for (int i = 0; i < commands.length; i++) {
            commands[i] = "print line-" + (i + 1) + "\\rforged";
        }
        commands[38] = "flood";
        commands[39] = "halt 5";
        assertStubError(ErrorCode.FILE_UPLOAD_FAILED, commands);

        String message = assertLogged(Level.ERROR, "exit code 5, " + SUBJECT);
        assertThat(message).contains("line-1").contains("line-10").doesNotContain("line-21", "\r", "xxx");
        assertThat(message.lines().skip(1)).hasSize(20).allMatch(line -> line.startsWith("    "));
    }

    @Test
    @DisplayName("无法启动、入口类不存在 → 26501，记 ERROR")
    void startFailure() {
        Path missing = dir.resolve("no-such-java");
        assertError(
                new MediaProcess(missing, WorkerStub.class.getName(), PATIENT),
                FileType.PNG,
                MediaSamples.png(10, 10),
                ErrorCode.FILE_UPLOAD_FAILED);
        assertLogged(Level.ERROR, "not started: " + SUBJECT);

        assertError(
                new MediaProcess(JAVA, "no.such.Main", PATIENT),
                FileType.PNG,
                MediaSamples.png(10, 10),
                ErrorCode.FILE_UPLOAD_FAILED);
        assertLogged(Level.ERROR, "exit code 1, " + SUBJECT);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "print no result",
                "thumbnails",
                "thumbnails\nresult OK 8 8",
                "thumbnails\nresult OK 8 8 0 0 ",
                "thumbnails\nresult OK -8 8 0 0",
                "thumbnails\nresult OK 20001 8 0 0",
                // 视频的结论
                "thumbnails\nresult OK 8 8 60 0",
                "result TOO_LARGE 30000 30000 0 99999",
                // 没有缩略图；缩略图不是 JPEG
                "result OK 8 8 0 0",
                "thumbnails\nbad-thumbnail <html>\nresult OK 8 8 0 0",
                "thumbnails\nbad-thumbnail \nresult OK 8 8 0 0"
            })
    @DisplayName("正常退出但没有结果，或结果的格式、取值、缩略图不可信 → 26501，记 ERROR")
    void rejectsForgedResult(String commands) {
        assertStubError(ErrorCode.FILE_UPLOAD_FAILED, commands.split("\n"));
        assertLogged(Level.ERROR, "no valid result, " + SUBJECT);
    }

    @Test
    @DisplayName("结果超长 → 不读入内存，按没有结果处理")
    void rejectsOversizedResult() {
        assertStubError(ErrorCode.FILE_UPLOAD_FAILED, "thumbnails", "result OK 8 8 0 0" + " ".repeat(100));
        assertLogged(Level.ERROR, "no valid result, " + SUBJECT);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "print missing",
                "sanitizing",
                "sanitized-text ",
                "sanitized-text <html>not an image</html>",
                // 格式与上传的不同
                "sanitized-text ÿØÿàxxxxxxxxxxxx",
                "sanitized-copy 65",
                "sanitized-directory"
            })
    @DisplayName("ADR-017 改写后的文件缺失、为空、过长、格式不符或不是普通文件 → 26501，记 ERROR")
    void rejectsInvalidSanitizedFile(String command) {
        assertStubError(ErrorCode.FILE_UPLOAD_FAILED, "thumbnails", command, "result OK 8 8 0 0");
        assertLogged(Level.ERROR, "no valid sanitized file, " + SUBJECT);
    }

    @Test
    @DisplayName("ADR-017 改写后的文件是符号链接 → 26501")
    void rejectsSanitizedLink() throws IOException {
        Path probe = dir.resolve("probe");
        try {
            Files.createSymbolicLink(probe, files.content());
            Files.delete(probe);
        } catch (IOException e) {
            assumeTrue(false, "no privilege to create symbolic links: " + e);
        }
        assertStubError(ErrorCode.FILE_UPLOAD_FAILED, "thumbnails", "sanitized-link", "result OK 8 8 0 0");
        assertLogged(Level.ERROR, "no valid sanitized file, " + SUBJECT);
    }

    @Test
    @DisplayName("api/system.md 4.5 图片改写后最多比上传的多 64 字节；视频的长度必须与上传的相等")
    void limitsSanitizedLength() throws IOException {
        assertThat(runStub("thumbnails", "sanitized-copy 64", "result OK 8 8 0 0"))
                .isEqualTo(new MediaInfo(8, 8, null));

        assertThat(run(stub(), FileType.MP4, WorkerStub.content(FileType.MP4, "sanitized-copy 0", "result OK 8 8 1 0")))
                .isEqualTo(new MediaInfo(8, 8, 1));
        for (String command : List.of("sanitized-copy -1", "sanitized-copy 1")) {
            byte[] content = WorkerStub.content(FileType.MP4, command, "result OK 8 8 1 0");
            assertError(stub(), FileType.MP4, content, ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    @Test
    @DisplayName("请求线程被中断：子进程随即结束 → 26501，中断标志保留")
    void endsProcessWhenInterrupted() throws Exception {
        MediaProcess process = stub();
        Files.write(files.content(), WorkerStub.content("print ready", "hang"));
        boolean[] isInterrupted = new boolean[1];
        ErrorCode[] error = new ErrorCode[1];
        Thread request = Thread.ofVirtual().start(() -> {
            try {
                process.run(files, FileType.PNG, SUBJECT);
            } catch (BizException e) {
                error[0] = e.getErrorCode();
                isInterrupted[0] = Thread.currentThread().isInterrupted();
            }
        });
        awaitReady();

        request.interrupt();
        assertThat(request.join(Duration.ofSeconds(10))).isTrue();
        assertThat(error[0]).isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        assertThat(isInterrupted[0]).isTrue();
        assertNoChildProcess();
    }

    @Test
    @DisplayName("停止应用：运行中的子进程随即结束 → 26501，此后不再启动新的")
    void endsProcessOnStop() throws Exception {
        MediaProcess process = stub();
        Files.write(files.content(), WorkerStub.content("print ready", "hang"));
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<ErrorCode> request = executor.submit(() -> assertThatExceptionOfType(BizException.class)
                    .isThrownBy(() -> process.run(files, FileType.PNG, SUBJECT))
                    .actual()
                    .getErrorCode());
            awaitReady();
            process.stop();
            assertThat(request.get()).isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        }
        Files.delete(files.output());
        assertError(process, FileType.PNG, WorkerStub.content("print ready"), ErrorCode.FILE_UPLOAD_FAILED);
        assertThat(files.output()).doesNotExist();
    }

    @Test
    @DisplayName("停止应用：上下文关闭事件先于 Web 服务器优雅停机结束子进程，在途上传随即 26501，不等处理时限（CR-T-010 问题 16）")
    void endsProcessBeforeGracefulShutdown() throws Exception {
        MediaProcess process = stub();
        Files.write(files.content(), WorkerStub.content("print ready", "hang"));
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<ErrorCode> upload = executor.submit(() -> assertThatExceptionOfType(BizException.class)
                    .isThrownBy(() -> process.run(files, FileType.PNG, SUBJECT))
                    .actual()
                    .getErrorCode());
            awaitReady();
            GracefulShutdown webServer = new GracefulShutdown(upload);

            try (GenericApplicationContext context = new GenericApplicationContext()) {
                context.registerBean(MediaProcess.class, () -> process);
                context.registerBean(GracefulShutdown.class, () -> webServer);
                context.refresh();
            }

            assertThat(webServer.inFlightResult).isEqualTo(ErrorCode.FILE_UPLOAD_FAILED);
        }
        assertNoChildProcess();
    }

    @Test
    @DisplayName("停止应用：子上下文关闭不结束本上下文的子进程")
    void ignoresChildContextClosing() throws Exception {
        MediaProcess process = stub();
        try (GenericApplicationContext parent = new GenericApplicationContext()) {
            parent.registerBean(MediaProcess.class, () -> process);
            parent.refresh();
            try (GenericApplicationContext child = new GenericApplicationContext(parent)) {
                child.refresh();
            }

            assertThat(run(process, FileType.PNG, WorkerStub.content("thumbnails", "sanitized", "result OK 8 8 0 0")))
                    .isEqualTo(new MediaInfo(8, 8, null));
        }
    }

    /** 代替 Web 服务器的优雅停机：停止时等在途请求结束，最多等 10 秒（短于子进程的处理时限）。 */
    private static final class GracefulShutdown implements SmartLifecycle {

        private final Future<ErrorCode> inFlight;
        private volatile boolean isRunning;
        private volatile ErrorCode inFlightResult;

        GracefulShutdown(Future<ErrorCode> inFlight) {
            this.inFlight = inFlight;
        }

        @Override
        public void start() {
            isRunning = true;
        }

        @Override
        public void stop() {
            try {
                inFlightResult = inFlight.get(10, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException("in-flight upload did not end before graceful shutdown timed out", e);
            } finally {
                isRunning = false;
            }
        }

        @Override
        public boolean isRunning() {
            return isRunning;
        }
    }

    @Test
    @DisplayName("启动自检：正常时通过；子进程不可用时应用启动失败，并提示先展开 JAR")
    void selfCheck() {
        assertThatCode(() -> new MediaProcess().selfCheck()).doesNotThrowAnyException();
        assertThatThrownBy(() -> new MediaProcess(JAVA, "no.such.Main", PATIENT).selfCheck())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("-Djarmode=tools");
    }

    private static MediaProcess stub() {
        return new MediaProcess(JAVA, WorkerStub.class.getName(), PATIENT);
    }

    private MediaInfo runStub(String... commands) throws IOException {
        return run(stub(), FileType.PNG, WorkerStub.content(commands));
    }

    private void assertStubError(ErrorCode expected, String... commands) {
        assertError(stub(), FileType.PNG, WorkerStub.content(commands), expected);
    }

    private MediaInfo run(MediaProcess process, FileType type, byte[] content) throws IOException {
        Files.write(files.content(), content);
        return process.run(files, type, SUBJECT);
    }

    private void assertError(MediaProcess process, FileType type, byte[] content, ErrorCode expected) {
        assertThatExceptionOfType(BizException.class)
                .isThrownBy(() -> run(process, type, content))
                .extracting(BizException::getErrorCode)
                .isEqualTo(expected);
        assertNoChildProcess();
    }

    private void awaitReady() {
        Poll.until(Duration.ofSeconds(20), "child process output", () -> {
            try {
                return Files.exists(files.output()) && Files.size(files.output()) > 0;
            } catch (IOException e) {
                return false;
            }
        });
    }

    /** 返回最后一条该级别、包含 {@code text} 的日志。 */
    private String assertLogged(Level level, String text) {
        List<String> messages = logs.list.stream()
                .filter(event -> event.getLevel() == level)
                .map(ILoggingEvent::getFormattedMessage)
                .filter(message -> message.contains(text))
                .toList();
        assertThat(messages)
                .as("%s log with '%s' in %s", level, text, logs.list)
                .isNotEmpty();
        return messages.getLast();
    }

    private static void assertNoChildProcess() {
        assertThat(ProcessHandle.current().children()).isEmpty();
    }
}
