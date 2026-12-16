package com.inkstone.system.domain;

import java.nio.file.Path;

/**
 * 主进程与上传处理子进程交换文件的约定（architecture.md ADR-016）：一次上传一个工作目录，文件名固定，不含任何用户输入。
 *
 * @param dir 工作目录
 */
public record MediaFiles(Path dir) {

    /** 上传内容，由主进程写入。 */
    public Path content() {
        return dir.resolve("content");
    }

    /** 处理结果 {@link MediaResult}，由子进程最后写入。 */
    public Path result() {
        return dir.resolve("result");
    }

    /** 800px 宽缩略图（JPEG），由子进程写入；视频没有。 */
    public Path largeThumbnail() {
        return dir.resolve("thumbnail-800.jpg");
    }

    /** 400px 宽缩略图（JPEG），由子进程写入；视频没有。 */
    public Path smallThumbnail() {
        return dir.resolve("thumbnail-400.jpg");
    }

    /** 子进程的标准输出与标准错误。 */
    public Path output() {
        return dir.resolve("output.log");
    }

    /** JVM 崩溃报告。 */
    public Path crashLog() {
        return dir.resolve("crash.log");
    }
}
