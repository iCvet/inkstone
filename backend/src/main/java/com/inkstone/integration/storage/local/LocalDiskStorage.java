package com.inkstone.integration.storage.local;

import com.inkstone.integration.ExternalServiceException;
import com.inkstone.integration.storage.StoragePort;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * {@code inkstone.storage.provider=local}（ADR-011）：文件存放在 {@code inkstone.storage.root}（← {@code INKSTONE_FILE_ROOT}）下的
 * {@code public/} 与 {@code private/}。公开文件的 URL 为 {@code /files/pub/<相对路径>}，demo / test 由 Nginx 直出，dev 见
 * {@link DevPublicFileConfig}。
 *
 * <p>防目录穿越有两层：存储键逐段按白名单校验（不可能出现 {@code ..}、绝对路径与反斜杠）；文件的真实路径（解析符号链接后）必须仍在键所属的
 * 目录内。
 */
@Component
@ConditionalOnProperty(name = "inkstone.storage.provider", havingValue = "local")
public class LocalDiskStorage implements StoragePort {

    static final String PUBLIC_URL_PREFIX = "/files/pub/";

    private static final Pattern KEY = Pattern.compile("(public|private)(/[A-Za-z0-9][A-Za-z0-9._-]*)+");

    private final Path root;

    /** 启动时建好两个子目录，目录不可写时启动失败。 */
    public LocalDiskStorage(@Value("${inkstone.storage.root}") String root) throws IOException {
        this.root = Path.of(root).toAbsolutePath().normalize();
        Files.createDirectories(this.root.resolve(PUBLIC_PREFIX));
        Files.createDirectories(this.root.resolve(PRIVATE_PREFIX));
    }

    @Override
    public void put(String key, InputStream content) {
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            requireInsideArea(target.getParent(), key);
            try (OutputStream out =
                    Files.newOutputStream(target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                content.transferTo(out);
            } catch (FileAlreadyExistsException e) {
                throw e;
            } catch (IOException | RuntimeException e) {
                deletePartial(target, e);
                throw e;
            }
        } catch (IOException e) {
            throw new ExternalServiceException("storage put failed: " + key, e);
        }
    }

    @Override
    public InputStream openStream(String key) {
        Path path = resolve(key);
        try {
            requireInsideArea(path, key);
            return Files.newInputStream(path);
        } catch (IOException e) {
            throw new ExternalServiceException("storage open failed: " + key, e);
        }
    }

    @Override
    public void delete(String key) {
        Path path = resolve(key);
        try {
            if (Files.exists(path)) {
                requireInsideArea(path, key);
                Files.delete(path);
            }
        } catch (IOException e) {
            throw new ExternalServiceException("storage delete failed: " + key, e);
        }
    }

    @Override
    public String publicUrl(String key) {
        if (!key.startsWith(PUBLIC_PREFIX)) {
            throw new IllegalArgumentException("not a public storage key: " + key);
        }
        return PUBLIC_URL_PREFIX + key.substring(PUBLIC_PREFIX.length());
    }

    private Path resolve(String key) {
        if (!KEY.matcher(key).matches()) {
            throw new ExternalServiceException("invalid storage key");
        }
        return root.resolve(key);
    }

    /** {@code existing} 解析符号链接后必须仍在键所属的 public/ 或 private/ 内。 */
    private void requireInsideArea(Path existing, String key) throws IOException {
        Path area = root.resolve(key.substring(0, key.indexOf('/')));
        if (!existing.toRealPath().startsWith(area.toRealPath())) {
            throw new IOException("path escapes the storage area");
        }
    }

    private static void deletePartial(Path target, Exception cause) {
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            cause.addSuppressed(e);
        }
    }
}
