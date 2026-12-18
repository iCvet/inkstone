package com.inkstone.system.service;

import com.inkstone.support.MediaSamples;
import com.inkstone.system.domain.FileType;
import com.inkstone.system.domain.MediaFiles;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 代替 {@code MediaWorker} 的子进程入口：按上传内容中的指令行事，用来重现各种异常结局。上传内容的文件头是真实的魔数。 */
final class WorkerStub {

    /** 指令 {@code sanitized} 写出的内容，与上传内容不同。 */
    static final byte[] SANITIZED = MediaSamples.concat(head(FileType.PNG), MediaSamples.ascii("sanitized"));

    private WorkerStub() {}

    private static byte[] head(FileType type) {
        byte[] sample = type == FileType.MP4 ? MediaSamples.mp4(8, 8, 1000) : MediaSamples.pngHeaderOnly(1, 1);
        return Arrays.copyOf(sample, FileType.HEAD_LENGTH);
    }

    /** @param commands 依次执行的指令，见 {@link #execute} */
    static byte[] content(String... commands) {
        return content(FileType.PNG, commands);
    }

    static byte[] content(FileType type, String... commands) {
        return MediaSamples.concat(head(type), String.join("\n", commands).getBytes(StandardCharsets.UTF_8));
    }

    public static void main(String[] args) throws Exception {
        MediaFiles files = new MediaFiles(Path.of(args[0]));
        byte[] content = Files.readAllBytes(files.content());
        String commands = new String(
                content, FileType.HEAD_LENGTH, content.length - FileType.HEAD_LENGTH, StandardCharsets.UTF_8);
        for (String command : commands.split("\n")) {
            String[] parts = command.split(" ", 2);
            execute(files, parts[0], parts.length == 1 ? "" : parts[1]);
        }
    }

    private static void execute(MediaFiles files, String command, String argument) throws Exception {
        switch (command) {
            case "print" -> System.out.println(argument.replace("\\r", "\r"));
            // 远超任何管道缓冲区，且没有人在读
            case "flood" -> System.out.print("x".repeat(1024 * 1024));
            case "litter" ->
                Files.createDirectories(files.dir().resolve("a/b"))
                        .resolve("c")
                        .toFile()
                        .createNewFile();
            case "thumbnails" -> {
                Files.write(files.largeThumbnail(), MediaSamples.jpeg(8, 8));
                Files.write(files.smallThumbnail(), MediaSamples.jpeg(4, 4));
            }
            case "bad-thumbnail" -> Files.writeString(files.smallThumbnail(), argument);
            case "sanitizing" -> Files.write(files.sanitizing(), SANITIZED);
            case "sanitized" -> Files.write(files.sanitized(), SANITIZED);
            case "sanitized-text" -> Files.writeString(files.sanitized(), argument, StandardCharsets.ISO_8859_1);
            // 与上传内容相同，另加指定的字节数（可以为负）
            case "sanitized-copy" -> {
                byte[] content = Files.readAllBytes(files.content());
                Files.write(files.sanitized(), Arrays.copyOf(content, content.length + Integer.parseInt(argument)));
            }
            case "sanitized-directory" -> Files.createDirectory(files.sanitized());
            case "sanitized-link" -> Files.createSymbolicLink(files.sanitized(), files.content());
            case "result" -> Files.writeString(files.result(), argument);
            case "require-isolation" -> requireIsolation(files);
            case "exhaust-heap" -> exhaustHeap();
            case "hang" -> Thread.sleep(Long.MAX_VALUE);
            // 不走关闭钩子，等同于被系统终止
            case "halt" -> Runtime.getRuntime().halt(Integer.parseInt(argument));
            default -> throw new IOException("unknown command: " + command);
        }
    }

    private static void requireIsolation(MediaFiles files) {
        // SystemRoot 由 JDK 在 Windows 上补入，缺少它不能启动
        List<String> variables = System.getenv().keySet().stream()
                .filter(name -> !name.equalsIgnoreCase("SystemRoot"))
                .toList();
        require(variables.isEmpty(), "environment " + variables);
        require(System.getProperty("java.io.tmpdir").equals(files.dir().toString()), "java.io.tmpdir");
        require(
                Runtime.getRuntime().maxMemory() <= 512L * 1024 * 1024,
                "heap " + Runtime.getRuntime().maxMemory());
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private static void exhaustHeap() {
        List<byte[]> blocks = new ArrayList<>();
        while (true) {
            blocks.add(new byte[16 * 1024 * 1024]);
        }
    }
}
