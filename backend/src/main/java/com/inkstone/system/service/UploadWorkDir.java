package com.inkstone.system.service;

import com.inkstone.system.domain.MediaFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 一次上传的临时工作目录；关闭时连同子进程留下的全部文件一起删除。须在子进程结束之后关闭。 */
final class UploadWorkDir implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(UploadWorkDir.class);

    private static final int MAX_DELETE_ATTEMPTS = 20;
    private static final long DELETE_RETRY_MILLIS = 50;

    private final MediaFiles files;

    private UploadWorkDir(MediaFiles files) {
        this.files = files;
    }

    static UploadWorkDir create() throws IOException {
        return new UploadWorkDir(
                new MediaFiles(Files.createTempDirectory("inkstone-upload-").toAbsolutePath()));
    }

    MediaFiles files() {
        return files;
    }

    /** 失败时稍候重试：Windows 上子进程被强制结束后，它打开的文件要过几毫秒才能删除。 */
    @Override
    public void close() {
        // 先清除中断标志，重试之间才会真正等待
        boolean isInterrupted = Thread.interrupted();
        for (int attempt = 1; !deleteAll(attempt == MAX_DELETE_ATTEMPTS) && attempt < MAX_DELETE_ATTEMPTS; attempt++) {
            try {
                Thread.sleep(DELETE_RETRY_MILLIS);
            } catch (InterruptedException e) {
                isInterrupted = true;
            }
        }
        if (isInterrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private boolean deleteAll(boolean isLastAttempt) {
        try (Stream<Path> tree = Files.walk(files.dir())) {
            List<Path> deepestFirst = tree.sorted(Comparator.reverseOrder()).toList();
            for (Path path : deepestFirst) {
                Files.delete(path);
            }
            return true;
        } catch (IOException | UncheckedIOException e) {
            if (isLastAttempt) {
                log.warn("upload work dir not deleted: {}", files.dir(), e);
            }
            return false;
        }
    }
}
