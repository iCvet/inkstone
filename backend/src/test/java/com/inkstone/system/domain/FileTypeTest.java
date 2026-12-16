package com.inkstone.system.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.support.MediaSamples;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 按文件头魔数识别格式（api/system.md 第 1 节）。 */
class FileTypeTest {

    @Test
    @DisplayName("识别 jpg、png、webp、mp4")
    void detectsSupportedTypes() {
        assertThat(FileType.detect(head(MediaSamples.jpeg(8, 8)))).contains(FileType.JPEG);
        assertThat(FileType.detect(head(MediaSamples.png(8, 8)))).contains(FileType.PNG);
        assertThat(FileType.detect(head(MediaSamples.webp(8, 8)))).contains(FileType.WEBP);
        assertThat(FileType.detect(head(MediaSamples.mp4(8, 8, 1000)))).contains(FileType.MP4);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "MZ\u0090\u0000\u0003\u0000\u0000\u0000\u0004\u0000\u0000\u0000",
                "GIF89a\u0001\u0000\u0001\u0000\u0000\u0000",
                "<svg xmlns='",
                "<html><body>",
                "%PDF-1.7\n%aa",
                "RIFF\u0000\u0000\u0000\u0000WAVE",
                "\u0000\u0000\u0000\u0018ftypheic",
                "\u0000\u0000\u0000\u0018ftypavif",
                "\u0000\u0000\u0000\u0018ftypqt  ",
                "\u0000\u0000\u0000\u0018ftyp"
            })
    @DisplayName("其他格式与不完整的文件头不识别")
    void ignoresEverythingElse(String head) {
        assertThat(FileType.detect(head.getBytes(StandardCharsets.ISO_8859_1))).isEmpty();
    }

    private static byte[] head(byte[] content) {
        return Arrays.copyOf(content, FileType.HEAD_LENGTH);
    }
}
