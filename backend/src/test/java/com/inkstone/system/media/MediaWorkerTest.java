package com.inkstone.system.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

import com.inkstone.support.MediaSamples;
import com.inkstone.support.Mp4Builder;
import com.inkstone.support.Mp4Parts;
import com.inkstone.support.Poll;
import com.inkstone.support.PrivacySamples;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 子进程入口在进程内的行为；以真实子进程运行的情形见 {@code MediaProcessTest}。 */
class MediaWorkerTest {

    @TempDir
    Path dir;

    private MediaFiles files;

    @BeforeEach
    void setUp() {
        files = new MediaFiles(dir);
    }

    @Test
    @DisplayName("图片：写出结果、改写后的文件与两张 JPEG 缩略图")
    void processesImage() throws IOException {
        byte[] plain = MediaSamples.webp(1000, 500);
        byte[] upload = MediaSamples.concat(plain, MediaSamples.ascii(PrivacySamples.PLANT));
        assertThat(process(upload)).isEqualTo("OK 1000 500 0 0");
        assertThat(files.sanitized()).hasBinaryContent(plain);
        assertThat(files.sanitizing()).doesNotExist();
        for (Path thumbnail : new Path[] {files.largeThumbnail(), files.smallThumbnail()}) {
            assertThat(FileType.detect(Files.readAllBytes(thumbnail))).contains(FileType.JPEG);
        }
    }

    @Test
    @DisplayName("REQ-008-AC12 视频：在上传内容上原地改写后改名为要保存的文件，长度不变、只剩白名单；宽高按旋转后的显示方向；没有缩略图")
    void processesVideo() throws IOException {
        byte[] video = Mp4Builder.v3().build();
        assertThat(process(video)).isEqualTo("OK 360 640 3 0");
        byte[] saved = Files.readAllBytes(files.sanitized());
        assertThat(saved).hasSameSizeAs(video);
        Mp4Parts.assertSanitized(saved);
        Mp4Parts.assertSameMedia(saved, video);
        assertThat(files.content()).doesNotExist();
        assertThat(files.largeThumbnail()).doesNotExist();
        assertThat(files.smallThumbnail()).doesNotExist();
    }

    @Test
    @DisplayName("内容不可用：只写出原因的类别，没有可保存的文件；同时截断且超过像素上限时为损坏")
    void writesOnlyReasonWhenRejected() throws IOException {
        assertThat(process(MediaSamples.pngHeaderOnly(100, 100))).isEqualTo("CORRUPTED 0 0 0 0");
        byte[] oversized = MediaSamples.pngHeaderOnly(12_000, 9_000);
        assertThat(process(oversized)).isEqualTo("TOO_LARGE 12000 9000 0 8200");
        assertThat(process(Arrays.copyOf(oversized, oversized.length - 1))).isEqualTo("CORRUPTED 0 0 0 0");
        assertThat(process(MediaSamples.mp4("isom", "soun", 0, 0, 60_000))).isEqualTo("CORRUPTED 0 0 0 0");
        byte[] video = Mp4Builder.v1().build();
        assertThat(process(Arrays.copyOf(video, video.length - 1))).isEqualTo("CORRUPTED 0 0 0 0");
        assertThat(files.sanitized()).doesNotExist();
        assertThat(files.largeThumbnail()).doesNotExist();
        assertThat(files.smallThumbnail()).doesNotExist();
    }

    @Test
    @DisplayName("缩略图写不出去属于处理故障：抛出异常，不写结果")
    void failsWithoutResult() throws IOException {
        Files.write(files.content(), MediaSamples.png(10, 10));
        Files.createDirectory(files.smallThumbnail());
        assertThatIOException().isThrownBy(() -> MediaWorker.process(files));
        assertThat(files.result()).doesNotExist();
        assertThat(files.sanitized()).doesNotExist();
    }

    @Test
    @DisplayName("Linux 上内存不足时优先终止本进程：oom_score_adj 写为 1000；没有该文件时忽略")
    void prefersItselfAsOomVictim() throws IOException {
        Path oomScoreAdj = Files.writeString(dir.resolve("oom_score_adj"), "0");
        MediaWorker.preferAsOomVictim(oomScoreAdj);
        assertThat(oomScoreAdj).hasContent("1000");

        Path missing = dir.resolve("missing");
        MediaWorker.preferAsOomVictim(missing);
        assertThat(missing).doesNotExist();
    }

    @Test
    @DisplayName("主进程被强行终止时，子进程随之退出，不会一直占用处理器")
    void exitsWithParent() throws Exception {
        // 解码需要数分钟
        Files.write(files.content(), MediaSamples.webpWithRepeatedImage(4000, 4000, 1000));
        Process parent = java(ParentStub.class, dir).inheritIO().start();
        Optional<ProcessHandle> worker = Optional.empty();
        try {
            Path pidFile = dir.resolve("pid");
            Poll.until(Duration.ofSeconds(20), "worker started", () -> Files.exists(pidFile));
            worker = ProcessHandle.of(Long.parseLong(Files.readString(pidFile)));
            ProcessHandle decoding = worker.orElseThrow();
            // 启动 JVM 用不了 1 秒处理器时间：此时已在解码
            Poll.until(
                    Duration.ofSeconds(20),
                    "worker busy",
                    () -> decoding.info()
                            .totalCpuDuration()
                            .filter(cpu -> cpu.compareTo(Duration.ofSeconds(1)) > 0)
                            .isPresent());

            parent.destroyForcibly().waitFor();
            Poll.until(Duration.ofSeconds(10), "worker exit", () -> !decoding.isAlive());
        } finally {
            parent.destroyForcibly();
            worker.ifPresent(ProcessHandle::destroyForcibly);
        }
    }

    private static ProcessBuilder java(Class<?> mainClass, Path argument) {
        return new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp",
                System.getProperty("java.class.path"),
                mainClass.getName(),
                argument.toString());
    }

    /** 启动 {@link MediaWorker} 并写出其进程号，然后一直等待，直到被强行终止。 */
    static final class ParentStub {

        private ParentStub() {}

        public static void main(String[] args) throws Exception {
            Path dir = Path.of(args[0]);
            Process worker = java(MediaWorker.class, dir)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            Path partial = Files.writeString(dir.resolve("pid.tmp"), String.valueOf(worker.pid()));
            Files.move(partial, dir.resolve("pid"));
            Thread.sleep(Long.MAX_VALUE);
        }
    }

    private String process(byte[] content) throws IOException {
        Files.write(files.content(), content);
        Files.deleteIfExists(files.result());
        Files.deleteIfExists(files.sanitized());
        Files.deleteIfExists(files.largeThumbnail());
        Files.deleteIfExists(files.smallThumbnail());
        MediaWorker.process(files);
        return Files.readString(files.result());
    }
}
