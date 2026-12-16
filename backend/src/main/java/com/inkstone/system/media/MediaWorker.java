package com.inkstone.system.media;

import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaFiles;
import com.inkstone.system.domain.MediaResult;
import com.inkstone.system.media.ImageProcessor.ProcessedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * 上传处理子进程的入口：处理一个工作目录中的上传内容，写回结果与缩略图后退出（architecture.md ADR-016）。时限、堆上限与退出码的含义由启动它的
 * {@code system.service.MediaProcess} 决定。
 */
public final class MediaWorker {

    private MediaWorker() {}

    /** @param args 唯一的参数是工作目录，见 {@link MediaFiles} */
    public static void main(String[] args) throws IOException {
        preferAsOomVictim(Path.of("/proc/self/oom_score_adj"));
        exitWithParent();
        try {
            process(new MediaFiles(Path.of(args[0])));
        } catch (OutOfMemoryError e) {
            // 由类库代码抛出的（如 JNI 中分配失败）不触发 -XX:+ExitOnOutOfMemoryError
            System.exit(MediaResult.EXIT_OUT_OF_MEMORY);
        }
    }

    /** 容器内存不足时让系统先终止本进程，而不是应用主进程（architecture.md 7.2）；只有 Linux 有这个文件。 */
    static void preferAsOomVictim(Path oomScoreAdj) throws IOException {
        try {
            Files.writeString(oomScoreAdj, "1000", StandardOpenOption.WRITE);
        } catch (NoSuchFileException e) {
            // 不是 Linux
        }
    }

    /** 主进程被强行终止时来不及结束本进程，也不再有人计时：本进程随之退出，否则恶意文件会一直占用处理器。 */
    private static void exitWithParent() {
        ProcessHandle.current()
                .parent()
                .ifPresent(parent ->
                        parent.onExit().thenRun(() -> Runtime.getRuntime().halt(1)));
    }

    static void process(MediaFiles files) throws IOException {
        FileType type = detectType(files.content());
        MediaResult result;
        try {
            if (type == FileType.MP4) {
                result = MediaResult.ok(Mp4Inspector.inspect(files.content()));
            } else {
                ProcessedImage image = ImageProcessor.process(files.content(), type);
                Files.write(files.largeThumbnail(), image.largeThumbnail());
                Files.write(files.smallThumbnail(), image.smallThumbnail());
                result = MediaResult.ok(image.media());
            }
        } catch (MediaRejectedException e) {
            e.printStackTrace(System.out);
            result = e.result();
        }
        Files.writeString(files.result(), result.toLine());
    }

    private static FileType detectType(Path content) throws IOException {
        try (InputStream in = Files.newInputStream(content)) {
            return FileType.detect(in.readNBytes(FileType.HEAD_LENGTH))
                    .orElseThrow(() -> new IOException("unsupported file type"));
        }
    }
}
