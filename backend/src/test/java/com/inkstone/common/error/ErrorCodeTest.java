package com.inkstone.common.error;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 错误码目录与设计文档的一致性（T-004 DoD）：以 api.md 及 15 个分册的错误码表为期望逐码比对码号、HTTP 状态与文案；
 * data 键以 api.md 2.5 为期望（运行时解析，coding-standards 8.4）。设计文档变更而代码未同步时本测试失败。
 */
class ErrorCodeTest {

    /** 测试在 backend/ 目录下运行（architecture 8.1），设计文档位于仓库根目录的 docs/。 */
    private static final Path DESIGN_DIR = Path.of("..", "docs", "03-design");

    /** 错误码表的行：| 码 | HTTP | 文案 | …（各分册前三列一致）。 */
    private static final Pattern DOC_ROW = Pattern.compile("^\\| (\\d{5}) \\| (\\d{3}) \\| ([^|]+?) \\|");

    /** api.md 2.3 模块段 → 常量名前缀。 */
    private static final Map<Integer, String> SEGMENT_PREFIX = Map.ofEntries(
            entry(10, "ACCOUNT_"),
            entry(11, "SHOP_"),
            entry(12, "PRODUCT_"),
            entry(13, "CULTURE_"),
            entry(14, "KNOWLEDGE_"),
            entry(15, "GUIDE_"),
            entry(16, "CS_"),
            entry(17, "CART_"),
            entry(18, "TRADE_"),
            entry(19, "PAYMENT_"),
            entry(20, "FULFILLMENT_"),
            entry(21, "AFTERSALE_"),
            entry(22, "SETTLEMENT_"),
            entry(23, "SUPERVISE_"),
            entry(24, "MESSAGE_"),
            entry(25, "SYSTEM_"),
            entry(26, "FILE_"));

    /** api.md 2.5 表的行：| 码 | data 键（类型） | 文案占位符 | 分册 |（键列中的 {@code \|} 是转义的竖线）。 */
    private static final Pattern SECTION_2_5_ROW = Pattern.compile("^\\| (\\d{5}) \\| ((?:[^|\\\\]|\\\\\\|)+?) \\|");

    /** 键列中代码样式的 snake_case 键。 */
    private static final Pattern DATA_KEY = Pattern.compile("`([a-z][a-z0-9_]*)`");

    @Test
    @DisplayName("api.md 2.3 码不重复")
    void codesAreUnique() {
        assertThat(ErrorCode.values()).extracting(ErrorCode::getCode).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("api.md 2.1 / 2.3 模块码：前两位 = 模块段且常量名前缀一致；后三位分区决定 HTTP 状态")
    void moduleCodesFollowSegmentAndStatusPartition() {
        for (ErrorCode errorCode : ErrorCode.values()) {
            int code = errorCode.getCode();
            if (code >= 40000) {
                assertThat(code).as(errorCode.name()).isBetween(40000, 59999);
                continue;
            }
            assertThat(errorCode.name()).as("%d 的模块段", code).startsWith(SEGMENT_PREFIX.get(code / 1000));
            int tail = code % 1000;
            int expectedStatus = tail <= 399 ? 422 : tail <= 408 ? 404 : tail <= 499 ? 409 : 503;
            assertThat(errorCode.getHttpStatus().value())
                    .as("%d 的 HTTP 状态", code)
                    .isEqualTo(expectedStatus);
        }
    }

    @Test
    @DisplayName("错误码表与 api.md（2.2 / 2.4）及 15 个分册差异为 0：码号集合、HTTP 状态、文案逐码一致")
    void catalogMatchesDesignDocuments() throws IOException {
        Map<Integer, String[]> documented = documentedCodes();

        assertThat(Arrays.stream(ErrorCode.values()).map(ErrorCode::getCode).collect(Collectors.toSet()))
                .containsExactlyInAnyOrderElementsOf(documented.keySet());
        for (ErrorCode errorCode : ErrorCode.values()) {
            String[] doc = documented.get(errorCode.getCode());
            assertThat(errorCode.getHttpStatus().value())
                    .as("%d HTTP", errorCode.getCode())
                    .isEqualTo(Integer.parseInt(doc[0]));
            // 2.2 的「含义（统一文案）」列在文案后用括注补充说明（如 40001），只比对括注前的统一文案
            String expected = errorCode.getCode() >= 40000 ? doc[1].split("（")[0] : doc[1];
            assertThat(errorCode.getMessageTemplate())
                    .as("%d 文案", errorCode.getCode())
                    .isEqualTo(expected);
        }
    }

    @Test
    @DisplayName("data 键集合与 api.md 2.5 逐码一致：列出的码键集合与顺序相同，未列出的码无键（运行时解析 2.5 表）")
    void dataKeysMatchSection25() throws IOException {
        Map<Integer, List<String>> documented = section25();
        Map<Integer, List<String>> actual = new TreeMap<>();
        for (ErrorCode errorCode : ErrorCode.values()) {
            if (!errorCode.getDataKeys().isEmpty()) {
                actual.put(errorCode.getCode(), new ArrayList<>(errorCode.getDataKeys()));
            }
        }

        assertThat(actual).isEqualTo(documented);
    }

    @Test
    @DisplayName("2.5 表解析：只取顶层键，忽略括注中的嵌套字段与枚举值；「不带 data」的码无键")
    void section25ParsingRules() throws IOException {
        Map<Integer, List<String>> documented = section25();

        assertThat(documented.get(11007)).containsExactly("problems");
        assertThat(documented.get(18011)).containsExactly("problem_items");
        assertThat(documented.get(25001)).containsExactly("name", "range_text", "min_value", "max_value", "unit");
        assertThat(documented).doesNotContainKey(26006);
        assertThat(documented.get(50000)).containsExactly("failed_step");
    }

    @Test
    @DisplayName("每个文案占位符都在 getDataKeys() 中（api.md 1.4：占位符名 = data 键名）")
    void placeholdersAreDeclaredDataKeys() {
        for (ErrorCode errorCode : ErrorCode.values()) {
            assertThat(errorCode.getDataKeys())
                    .as("%d 的占位符", errorCode.getCode())
                    .containsAll(errorCode.getPlaceholders());
        }
        assertThat(ErrorCode.TRADE_PENDING_ORDER_LIMIT.getPlaceholders()).containsExactly("pending_count");
        assertThat(ErrorCode.FILE_SIZE_EXCEEDED.getPlaceholders()).containsExactly("kind_name", "max_size");
    }

    @Test
    @DisplayName("getDataKeys() 不可变且按声明顺序")
    void dataKeysAreImmutableAndOrdered() {
        Set<String> keys = ErrorCode.SYSTEM_PARAM_OUT_OF_RANGE.getDataKeys();

        assertThat(keys).containsExactly("name", "range_text", "min_value", "max_value", "unit");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> keys.add("x"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * 解析 api.md 2.5「失败响应 data 键目录」（coding-standards 8.4：期望值在运行时解析设计文档，不手抄）：键列去掉全角括注（类型、
     * 嵌套字段、枚举值）后取代码样式的 snake_case 键；写明「不带 data」的码不计入。
     */
    private static Map<Integer, List<String>> section25() throws IOException {
        List<String> lines = Files.readAllLines(DESIGN_DIR.resolve("api.md"), StandardCharsets.UTF_8);
        int start = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith("### 2.5 ")) {
                start = i + 1;
                break;
            }
        }
        assertThat(start).as("api.md 中的 2.5 节").isPositive();
        Map<Integer, List<String>> keys = new TreeMap<>();
        for (int i = start; i < lines.size() && !lines.get(i).startsWith("#"); i++) {
            Matcher row = SECTION_2_5_ROW.matcher(lines.get(i));
            if (!row.find()) {
                continue;
            }
            String column = row.group(2);
            if (column.contains("不带 `data`")) {
                continue;
            }
            List<String> rowKeys = new ArrayList<>();
            Matcher key = DATA_KEY.matcher(stripFullWidthParentheses(column));
            while (key.find()) {
                rowKeys.add(key.group(1));
            }
            assertThat(rowKeys).as("2.5 中 %s 的键", row.group(1)).isNotEmpty();
            assertThat(keys.put(Integer.parseInt(row.group(1)), rowKeys))
                    .as("2.5 中 %s 重复", row.group(1))
                    .isNull();
        }
        assertThat(keys).as("2.5 表解析结果").isNotEmpty();
        return keys;
    }

    /** 去掉（可嵌套的）全角括注。 */
    private static String stripFullWidthParentheses(String text) {
        StringBuilder kept = new StringBuilder();
        int depth = 0;
        for (char c : text.toCharArray()) {
            if (c == '（') {
                depth++;
            } else if (c == '）') {
                depth = Math.max(0, depth - 1);
            } else if (depth == 0) {
                kept.append(c);
            }
        }
        return kept.toString();
    }

    /** 解析 api.md 与 api/*.md 中的错误码表；同一码在多处登记时 HTTP 与文案必须相同（分册之间无冲突）。 */
    private static Map<Integer, String[]> documentedCodes() throws IOException {
        List<Path> files = new ArrayList<>();
        files.add(DESIGN_DIR.resolve("api.md"));
        try (Stream<Path> volumes = Files.list(DESIGN_DIR.resolve("api"))) {
            volumes.filter(path -> path.toString().endsWith(".md")).sorted().forEach(files::add);
        }
        assertThat(files).as("api.md + 15 个分册").hasSize(16);
        Map<Integer, String[]> codes = new LinkedHashMap<>();
        for (Path file : files) {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                Matcher matcher = DOC_ROW.matcher(line);
                if (!matcher.find()) {
                    continue;
                }
                int code = Integer.parseInt(matcher.group(1));
                String[] row = {matcher.group(2), matcher.group(3).strip()};
                String[] previous = codes.putIfAbsent(code, row);
                if (previous != null) {
                    assertThat(row).as("%d 在 %s 中与先前登记冲突", code, file).isEqualTo(previous);
                }
            }
        }
        assertThat(codes).as("错误码表解析结果").isNotEmpty();
        return codes;
    }
}
