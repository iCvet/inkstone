package com.inkstone.common.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 事件类型与聚合类型以 database.md 5.19 为准（coding-standards 7.3-2、8.4 守卫测试：期望值在运行时解析设计文档）。 */
class EventTypeCatalogTest {

    /** 测试在 backend/ 目录下运行，设计文档位于仓库根目录的 docs/。 */
    private static final Path DATABASE_MD = Path.of("..", "docs", "03-design", "database.md");

    private static final Pattern CODE_SPAN = Pattern.compile("`([^`]+)`");

    @Test
    @DisplayName("database.md 5.19 事件类型：编码集合一致，消费方队列一致（message → notice、payment → refund、knowledge → kb-embedding）")
    void eventTypesMatchDesign() throws IOException {
        Map<String, EventQueue> documented = new LinkedHashMap<>();
        for (String row : section519Rows()) {
            List<String> cells = cells(row);
            Matcher code = CODE_SPAN.matcher(cells.get(0));
            if (!code.matches()) {
                continue;
            }
            documented.put(code.group(1), queueOf(cells.get(3)));
        }
        assertThat(documented).as("database.md 5.19 解析结果").hasSizeGreaterThanOrEqualTo(20);

        Map<String, EventQueue> implemented = Arrays.stream(EventType.values())
                .collect(Collectors.toMap(EventType::code, EventType::queue, (a, b) -> a, LinkedHashMap::new));
        assertThat(implemented).isEqualTo(documented);
    }

    @Test
    @DisplayName("database.md 5.19 聚合类型 = 5.14 target_type + PAYMENT、RETURN_BACK、KB_CHUNK")
    void aggregateTypesMatchDesign() throws IOException {
        List<String> lines = Files.readAllLines(DATABASE_MD, StandardCharsets.UTF_8);
        Set<String> documented = new LinkedHashSet<>();
        documented.addAll(
                upperCodes(cells(row(lines, "| `msg_notice.target_type` |")).get(1)));
        documented.addAll(upperCodes(
                cells(row(lines, "| `sys_outbox_event.aggregate_type` |")).get(1)));
        assertThat(documented).as("database.md 解析结果").hasSizeGreaterThanOrEqualTo(11);

        assertThat(Arrays.stream(EventAggregateType.values()).map(Enum::name))
                .containsExactlyInAnyOrderElementsOf(documented);
    }

    private static List<String> section519Rows() throws IOException {
        List<String> lines = Files.readAllLines(DATABASE_MD, StandardCharsets.UTF_8);
        int start = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith("### 5.19 ")) {
                start = i;
                break;
            }
        }
        assertThat(start).as("database.md 5.19 标题").isNotNegative();
        // 第一张表（事件类型表）：标题后第一段连续的表格行
        int i = start + 1;
        while (i < lines.size() && !lines.get(i).startsWith("|")) {
            i++;
        }
        List<String> rows = new ArrayList<>();
        for (i += 2; i < lines.size() && lines.get(i).startsWith("|"); i++) {
            rows.add(lines.get(i));
        }
        return rows;
    }

    private static String row(List<String> lines, String prefix) {
        return lines.stream()
                .filter(line -> line.startsWith(prefix))
                .findFirst()
                .orElseThrow(() -> new AssertionError("database.md 中找不到 " + prefix));
    }

    private static List<String> cells(String row) {
        String trimmed = row.substring(1, row.lastIndexOf('|'));
        return Arrays.stream(trimmed.split("\\|")).map(String::trim).toList();
    }

    /** 只取全大写的编码（排除 {@code target_type} 这类字段名）。 */
    private static List<String> upperCodes(String cell) {
        Matcher matcher = CODE_SPAN.matcher(cell);
        List<String> codes = new ArrayList<>();
        while (matcher.find()) {
            if (matcher.group(1).matches("[A-Z_]+")) {
                codes.add(matcher.group(1));
            }
        }
        return codes;
    }

    private static EventQueue queueOf(String consumer) {
        if (consumer.startsWith("message")) {
            return EventQueue.NOTICE;
        }
        if (consumer.startsWith("payment")) {
            return EventQueue.REFUND;
        }
        if (consumer.startsWith("knowledge")) {
            return EventQueue.KB_EMBEDDING;
        }
        throw new AssertionError("database.md 5.19 未知消费方：" + consumer);
    }
}
