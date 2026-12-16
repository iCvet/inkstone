package com.inkstone.system.domain;

import com.baomidou.mybatisplus.annotation.EnumValue;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;

/**
 * 可上传的文件格式。只按文件头魔数识别，不看扩展名与请求中的 {@code Content-Type}（api/system.md 第 1 节）；数据库存 MIME
 * （{@code sys_file.mime_type}），下载时的 {@code Content-Type} 只可能是这里的取值。
 */
public enum FileType {
    JPEG("jpg", "image/jpeg"),
    PNG("png", "image/png"),
    WEBP("webp", "image/webp"),
    MP4("mp4", "video/mp4");

    /** {@link #detect} 需要的文件头长度。 */
    public static final int HEAD_LENGTH = 12;

    /**
     * mp4 的主品牌（{@code ftyp} 盒）。只认这些：HEIC / AVIF 图片与 QuickTime（{@code qt  }）用同样的盒结构，但不是 mp4。
     */
    private static final Set<String> MP4_BRANDS = Set.of(
            "isom", "iso2", "iso3", "iso4", "iso5", "iso6", "iso7", "iso8", "iso9", "mp41", "mp42", "avc1", "M4V ",
            "MSNV", "dash", "mmp4");

    private final String extension;

    @EnumValue
    private final String mimeType;

    FileType(String extension, String mimeType) {
        this.extension = extension;
        this.mimeType = mimeType;
    }

    /** 存储文件名与错误提示使用的扩展名（不含点）。 */
    public String extension() {
        return extension;
    }

    public String mimeType() {
        return mimeType;
    }

    /** @param head 文件开头的字节，文件不足 {@link #HEAD_LENGTH} 时更短 */
    public static Optional<FileType> detect(byte[] head) {
        String text = new String(head, StandardCharsets.ISO_8859_1);
        if (text.startsWith("ÿØÿ")) {
            return Optional.of(JPEG);
        }
        if (text.startsWith("\u0089PNG\r\n\u001A\n")) {
            return Optional.of(PNG);
        }
        if (text.length() < HEAD_LENGTH) {
            return Optional.empty();
        }
        if (text.startsWith("RIFF") && text.startsWith("WEBP", 8)) {
            return Optional.of(WEBP);
        }
        if (text.startsWith("ftyp", 4) && MP4_BRANDS.contains(text.substring(8, 12))) {
            return Optional.of(MP4);
        }
        return Optional.empty();
    }
}
