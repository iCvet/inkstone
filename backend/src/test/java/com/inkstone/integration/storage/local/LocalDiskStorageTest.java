package com.inkstone.integration.storage.local;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.inkstone.integration.ExternalServiceException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** 本地磁盘存储（ADR-011、architecture.md 3.4）。 */
class LocalDiskStorageTest {

    private static final String KEY = "private/2026/12/abc.jpg";
    private static final byte[] CONTENT = {1, 2, 3};

    @TempDir
    Path dir;

    private Path root;
    private LocalDiskStorage storage;

    @BeforeEach
    void setUp() throws IOException {
        root = dir.resolve("files");
        storage = new LocalDiskStorage(root.toString());
    }

    @Test
    @DisplayName("写入、读取、删除；重复删除不报错")
    void roundTrip() throws IOException {
        storage.put(KEY, content());
        try (InputStream in = storage.openStream(KEY)) {
            assertThat(in.readAllBytes()).isEqualTo(CONTENT);
        }
        assertThat(root.resolve(KEY)).exists();

        storage.delete(KEY);
        storage.delete(KEY);
        assertThat(root.resolve(KEY)).doesNotExist();
        assertFails(() -> storage.openStream(KEY));
    }

    @Test
    @DisplayName("不覆盖已有文件，已有内容不受影响")
    void neverOverwrites() throws IOException {
        storage.put(KEY, content());
        assertFails(() -> storage.put(KEY, new ByteArrayInputStream(new byte[10])));
        assertThat(root.resolve(KEY)).hasBinaryContent(CONTENT);
    }

    @Test
    @DisplayName("写入中途失败不留下残余文件")
    void removesPartialFile() throws IOException {
        InputStream broken = new InputStream() {
            private int served;

            @Override
            public int read() throws IOException {
                if (served++ < 5) {
                    return 1;
                }
                throw new IOException("broken");
            }
        };
        assertFails(() -> storage.put(KEY, broken));
        try (Stream<Path> paths = Files.walk(root)) {
            assertThat(paths.filter(Files::isRegularFile)).isEmpty();
        }
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "public/",
                "other/a.jpg",
                "public/../private/a.jpg",
                "public/./a.jpg",
                "public//a.jpg",
                "public/..\\..\\a.jpg",
                "public/a/..",
                "/public/a.jpg",
                "public/.hidden",
                "public/C:/a.jpg",
                "public/a.jpg\u0000.png",
                "public/a.jpg\n"
            })
    @DisplayName("NFR-007 存储键含穿越、绝对路径或非法字符时一律失败")
    void rejectsInvalidKeys(String key) {
        assertFails(() -> storage.put(key, content()));
        assertFails(() -> storage.openStream(key));
        assertFails(() -> storage.delete(key));
    }

    @Test
    @DisplayName("NFR-007 目录链接指向存储区之外时不读、不写、不删")
    void rejectsLinksLeavingTheArea() throws Exception {
        Path outside = Files.createDirectories(dir.resolve("outside"));
        Path secret = Files.write(outside.resolve("secret.jpg"), CONTENT);
        linkDirectory(root.resolve("public/link"), outside);
        linkDirectory(root.resolve("public/private-link"), root.resolve("private"));
        storage.put("private/a.jpg", content());

        assertFails(() -> storage.openStream("public/link/secret.jpg"));
        assertFails(() -> storage.openStream("public/private-link/a.jpg"));
        assertFails(() -> storage.delete("public/link/secret.jpg"));
        assertFails(() -> storage.put("public/link/new.jpg", content()));
        assertThat(secret).exists();
        assertThat(outside.resolve("new.jpg")).doesNotExist();
    }

    @Test
    @DisplayName("公开地址为 /files/pub/<相对路径>；私有文件没有公开地址")
    void publicUrl() {
        assertThat(storage.publicUrl("public/2026/11/7f3a.jpg")).isEqualTo("/files/pub/2026/11/7f3a.jpg");
        assertThatIllegalArgumentException().isThrownBy(() -> storage.publicUrl(KEY));
    }

    @Test
    @DisplayName("T-010 DoD dev 的根目录缺省 ./data/files，环境变量 INKSTONE_FILE_ROOT 可覆盖")
    void rootIsConfigurable() {
        ApplicationContextRunner dev = new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withPropertyValues("spring.profiles.active=dev");
        dev.run(context -> assertThat(context.getEnvironment().getProperty("inkstone.storage.root"))
                .isEqualTo("./data/files"));

        Path custom = dir.resolve("custom");
        dev.withPropertyValues("INKSTONE_FILE_ROOT=" + custom)
                .withUserConfiguration(LocalDiskStorage.class)
                .run(context -> {
                    context.getBean(LocalDiskStorage.class).put(KEY, content());
                    assertThat(custom.resolve(KEY)).hasBinaryContent(CONTENT);
                });
    }

    private static InputStream content() {
        return new ByteArrayInputStream(CONTENT);
    }

    private static void assertFails(ThrowingCallable call) {
        assertThatExceptionOfType(ExternalServiceException.class).isThrownBy(call);
    }

    /** Windows 创建符号链接需要特权，退而使用目录联接（junction），二者都由真实路径检查拦截。 */
    static void linkDirectory(Path link, Path target) throws Exception {
        try {
            Files.createSymbolicLink(link, target);
        } catch (IOException noPrivilege) {
            Process process = new ProcessBuilder(
                            List.of("cmd", "/c", "mklink", "/J", link.toString(), target.toString()))
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            assertThat(process.waitFor()).isZero();
        }
    }
}
