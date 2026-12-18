package com.inkstone.system.service;

import com.inkstone.common.error.BizException;
import com.inkstone.common.error.ErrorCode;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.FileUploadRule;
import com.inkstone.system.domain.MediaFiles;
import com.inkstone.system.domain.MediaInfo;
import com.inkstone.system.domain.MediaResult;
import com.inkstone.system.media.MediaWorker;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.stereotype.Component;

/**
 * 启动并管理解析上传内容的子进程（architecture.md ADR-016）：限时、限堆、清空环境变量，任何情况下返回时子进程都已结束。子进程处理的是不可信
 * 内容，它的输出一律检查后才使用。
 */
@Component
class MediaProcess implements ApplicationListener<ContextClosedEvent>, ApplicationContextAware {

    private static final Logger log = LoggerFactory.getLogger(MediaProcess.class);

    /** 128 + SIGKILL：容器内存不足时由系统终止。 */
    private static final int EXIT_KILLED = 137;

    /** 最大的缩略图（800 × 20000）不压缩时的字节数。 */
    private static final long MAX_THUMBNAIL_BYTES = 800L * FileUploadRule.MAX_IMAGE_SIDE_PX * 3;

    /** 改写后的图片允许比上传的大出的字节数：重建的方向信息可能比原来的长几个字节（api/system.md 4.5）。 */
    private static final int MAX_IMAGE_GROWTH_BYTES = 64;

    private static final int MAX_OUTPUT_LINES = 20;
    private static final int MAX_OUTPUT_BYTES = 8 * 1024;

    /** 1 × 1 的 PNG。 */
    private static final byte[] SELF_CHECK_IMAGE = Base64.getDecoder()
            .decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGP4//8/AAX+Av4N70a4AAAAAElFTkSuQmCC");

    private final Path javaExecutable;
    private final String mainClass;
    private final Duration timeout;

    private final Set<Process> running = new HashSet<>();
    private boolean isStopped;
    private ApplicationContext applicationContext;

    MediaProcess() {
        this(
                Path.of(System.getProperty("java.home"), "bin", "java"),
                MediaWorker.class.getName(),
                Duration.ofSeconds(20));
    }

    /** @param timeout 从启动子进程算起的处理时限 */
    MediaProcess(Path javaExecutable, String mainClass, Duration timeout) {
        this.javaExecutable = javaExecutable;
        this.mainClass = mainClass;
        this.timeout = timeout;
    }

    /** 类路径或镜像配置有误时应用启动失败，而不是等到用户上传。 */
    @PostConstruct
    void selfCheck() throws IOException {
        try (UploadWorkDir workDir = UploadWorkDir.create()) {
            Files.write(workDir.files().content(), SELF_CHECK_IMAGE);
            run(workDir.files(), FileType.PNG, "startup self-check");
        } catch (BizException e) {
            throw new IllegalStateException(
                    "media process self-check failed, see the log above. The executable jar cannot be started directly;"
                            + " extract it first: java -Djarmode=tools -jar inkstone.jar extract",
                    e);
        }
    }

    /**
     * 处理工作目录中的上传内容；成功时要保存的文件 {@link MediaFiles#sanitized()} 与缩略图在其中，且已通过检查。
     *
     * @param type 按文件头识别的格式
     * @param subject 上传者、用途、大小等，只用于日志
     * @throws BizException 内容不可用或处理超限 26008、26009；子进程自身的故障 26501
     */
    MediaInfo run(MediaFiles files, FileType type, String subject) {
        Process process;
        long uploadedBytes;
        try {
            uploadedBytes = Files.size(files.content());
            process = start(files);
        } catch (IOException e) {
            log.error("media process not started: {}", subject, e);
            throw BizException.of(ErrorCode.FILE_UPLOAD_FAILED);
        }
        boolean isFinished;
        try {
            isFinished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("media process interrupted: {}", subject);
            throw BizException.of(ErrorCode.FILE_UPLOAD_FAILED);
        } finally {
            kill(process);
            release(process);
        }
        if (isStopped()) {
            log.warn("media process ended by shutdown: {}", subject);
            throw BizException.of(ErrorCode.FILE_UPLOAD_FAILED);
        }
        if (!isFinished) {
            throw exceeded("no result within " + timeout, subject);
        }
        return switch (process.exitValue()) {
            case 0 -> readResult(files, type, uploadedBytes, subject);
            case MediaResult.EXIT_OUT_OF_MEMORY -> throw exceeded("heap exhausted", subject);
            case EXIT_KILLED -> throw exceeded("killed by the system, container out of memory", subject);
            default -> throw failed("exit code " + process.exitValue(), files, subject);
        };
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    /**
     * 停止应用时立即结束子进程（CR-T-010 问题 16）：关闭事件先于 Web 服务器的优雅停机发布，处理中与排队中的上传随即以 26501 结束，优雅停机不必等到
     * 处理时限；{@code @PreDestroy} 要等 Web 服务器处理完在途请求之后才执行，来不及。子上下文的关闭事件也会传到这里，只响应本上下文的关闭。
     */
    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        if (event.getApplicationContext() == applicationContext) {
            stop();
        }
    }

    /** 结束运行中的子进程，此后不再启动新的。 */
    synchronized void stop() {
        isStopped = true;
        running.forEach(Process::destroyForcibly);
    }

    private synchronized boolean isStopped() {
        return isStopped;
    }

    /** 不设置工作目录：开发环境的类路径可能是相对路径。 */
    private synchronized Process start(MediaFiles files) throws IOException {
        if (isStopped) {
            log.warn("media process not started: application is shutting down");
            throw BizException.of(ErrorCode.FILE_UPLOAD_FAILED);
        }
        ProcessBuilder builder = new ProcessBuilder(
                javaExecutable.toString(),
                "-Xmx512m",
                "-XX:+UseSerialGC",
                "-XX:+ExitOnOutOfMemoryError",
                "-Djava.awt.headless=true",
                "-Djava.io.tmpdir=" + files.dir(),
                "-XX:ErrorFile=" + files.crashLog(),
                "-cp",
                System.getProperty("java.class.path"),
                mainClass,
                files.dir().toString());
        // 其中有数据库与支付密钥，子进程不需要
        builder.environment().clear();
        // 写入文件而不是管道，不会因无人读取而阻塞
        builder.redirectErrorStream(true).redirectOutput(files.output().toFile());
        Process process = builder.start();
        running.add(process);
        return process;
    }

    private synchronized void release(Process process) {
        running.remove(process);
    }

    /** 强制结束并等到真正退出，之后才能删除它的工作目录。 */
    private static void kill(Process process) {
        process.destroyForcibly();
        // join 不响应中断
        process.onExit().join();
    }

    private static MediaInfo readResult(MediaFiles files, FileType type, long uploadedBytes, String subject) {
        MediaResult result = parseResult(files, type).orElseThrow(() -> failed("no valid result", files, subject));
        if (result.status() == MediaResult.Status.OK) {
            if (!isSanitized(files.sanitized(), type, uploadedBytes)) {
                throw failed("no valid sanitized file", files, subject);
            }
            return result.media();
        }
        log.debug("upload rejected: {}, {}, output:\n{}", subject, result, outputHead(files));
        if (result.status() == MediaResult.Status.TOO_LARGE) {
            throw BizException.of(ErrorCode.FILE_IMAGE_TOO_LARGE)
                    .with("suggested_side_px", result.suggestedSidePx())
                    .with("width", result.width())
                    .with("height", result.height());
        }
        throw BizException.of(ErrorCode.FILE_CORRUPTED);
    }

    private static Optional<MediaResult> parseResult(MediaFiles files, FileType type) {
        try {
            if (!isRegularFile(files.result(), MediaResult.MAX_LINE_LENGTH)) {
                return Optional.empty();
            }
            String line = new String(Files.readAllBytes(files.result()), StandardCharsets.US_ASCII);
            Optional<MediaResult> result = MediaResult.parse(line, type);
            boolean needsThumbnails =
                    type != FileType.MP4 && result.isPresent() && result.get().status() == MediaResult.Status.OK;
            if (needsThumbnails && !(isThumbnail(files.largeThumbnail()) && isThumbnail(files.smallThumbnail()))) {
                return Optional.empty();
            }
            return result;
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static boolean isThumbnail(Path file) throws IOException {
        return hasFormat(file, FileType.JPEG, MAX_THUMBNAIL_BYTES);
    }

    private static boolean isSanitized(Path file, FileType type, long uploadedBytes) {
        try {
            // 视频原地改写，长度不变
            return type == FileType.MP4
                    ? hasFormat(file, type, uploadedBytes) && Files.size(file) == uploadedBytes
                    : hasFormat(file, type, uploadedBytes + MAX_IMAGE_GROWTH_BYTES);
        } catch (IOException e) {
            return false;
        }
    }

    /** 只看文件类型、长度与文件头，不解析内容。 */
    private static boolean hasFormat(Path file, FileType type, long maxBytes) throws IOException {
        if (!isRegularFile(file, maxBytes)) {
            return false;
        }
        try (InputStream in = Files.newInputStream(file)) {
            return FileType.detect(in.readNBytes(FileType.HEAD_LENGTH))
                    .filter(type::equals)
                    .isPresent();
        }
    }

    private static boolean isRegularFile(Path file, long maxBytes) throws IOException {
        return Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) && Files.size(file) <= maxBytes;
    }

    private static BizException exceeded(String reason, String subject) {
        log.warn("media processing exceeded its limits: {}, {}", reason, subject);
        return BizException.of(ErrorCode.FILE_CORRUPTED);
    }

    private static BizException failed(String reason, MediaFiles files, String subject) {
        log.error("media process failed: {}, {}, output:\n{}", reason, subject, outputHead(files));
        return BizException.of(ErrorCode.FILE_UPLOAD_FAILED);
    }

    /** 每行缩进并去掉控制字符，不能伪造日志行。 */
    private static String outputHead(MediaFiles files) {
        try (InputStream in = Files.newInputStream(files.output())) {
            return new String(in.readNBytes(MAX_OUTPUT_BYTES), StandardCharsets.UTF_8)
                    .lines()
                    .limit(MAX_OUTPUT_LINES)
                    .map(line -> "    " + line.replaceAll("\\p{Cntrl}", " "))
                    .collect(Collectors.joining("\n"));
        } catch (IOException e) {
            return "    (unreadable: " + e + ")";
        }
    }
}
