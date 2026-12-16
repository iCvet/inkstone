package com.inkstone.system.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.audit.OperatorType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 上传规则与设计文档 api/system.md 4.2 的表格逐行一致。 */
class FileUploadRuleTest {

    private static final Path DESIGN = Path.of("..", "docs", "03-design", "api", "system.md");
    private static final Pattern PURPOSE = Pattern.compile("^\\| `([A-Z_]+)`");
    private static final Pattern PIXELS = Pattern.compile("≥ (\\d+)px");
    private static final Map<String, OperatorType> CLIENTS =
            Map.of("买家", OperatorType.BUYER, "商家", OperatorType.MERCHANT, "运营", OperatorType.OPS);

    @Test
    @DisplayName("REQ-008 / REQ-011 / REQ-013 各用途的端、格式、大小、尺寸、时长与可见性同 system.md 4.2")
    void matchesDesignTable() throws IOException {
        String design = Files.readString(DESIGN);
        String section = design.substring(design.indexOf("### 4.2 "), design.indexOf("### 4.3 "));
        Map<FilePurpose, FileUploadRule> expected = new EnumMap<>(FilePurpose.class);
        section.lines().forEach(line -> {
            Matcher purpose = PURPOSE.matcher(line);
            if (purpose.find()) {
                expected.put(FilePurpose.valueOf(purpose.group(1)), parse(line.split("\\|")));
            }
        });

        assertThat(expected).containsOnlyKeys(FilePurpose.values());
        expected.forEach((purpose, rule) ->
                assertThat(FileUploadRule.of(purpose)).as(purpose.name()).isEqualTo(rule));
    }

    /** 列：1 用途、2 端、3 格式、4 大小、5 尺寸 / 时长、6 可见性。 */
    private static FileUploadRule parse(String[] cells) {
        Set<OperatorType> clients = CLIENTS.entrySet().stream()
                .filter(client -> cells[2].contains(client.getKey()))
                .map(Map.Entry::getValue)
                .collect(Collectors.toSet());
        List<FileType> types = Arrays.stream(cells[3].split("/"))
                .map(String::trim)
                .map(FileUploadRuleTest::byExtension)
                .toList();
        if (types.contains(FileType.MP4)) {
            assertThat(cells[5]).contains("≤ " + FileUploadRule.MAX_VIDEO_MINUTES + " 分钟");
        }
        Matcher pixels = PIXELS.matcher(cells[5]);
        return new FileUploadRule(
                clients,
                types,
                Integer.parseInt(cells[4].replace("MB", "").trim()),
                pixels.find() ? Integer.parseInt(pixels.group(1)) : 0,
                cells[5].contains("正方形"),
                cells[6].contains("公开") ? FileVisibility.PUBLIC : FileVisibility.PRIVATE);
    }

    private static FileType byExtension(String extension) {
        return Arrays.stream(FileType.values())
                .filter(type -> type.extension().equals(extension))
                .findFirst()
                .orElseThrow();
    }
}
