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
 * data 键以 api.md 2.5 为期望。设计文档变更而代码未同步时本测试失败。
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

    /** api.md 2.5 失败响应 data 键目录（V1.5）：列出的码键集合相同，未列出的码无键。 */
    private static final Map<Integer, List<String>> SECTION_2_5 = Map.ofEntries(
            entry(10001, List.of("retry_after_seconds")),
            entry(10006, List.of("locked_until", "minutes")),
            entry(10101, List.of("max")),
            entry(11002, List.of("field")),
            entry(11005, List.of("max")),
            entry(11007, List.of("problems")),
            entry(11409, List.of("status", "reviewed_at")),
            entry(12001, List.of("problems")),
            entry(12009, List.of("max", "count")),
            entry(12010, List.of("field")),
            entry(12011, List.of("spec_values", "sku_ids")),
            entry(12012, List.of("sku_id", "current_stock")),
            entry(12409, List.of("current_status")),
            entry(13001, List.of("archive_version_id", "version_no")),
            entry(13003, List.of("problems")),
            entry(13005, List.of("status")),
            entry(13006, List.of("field")),
            entry(13007, List.of("problems")),
            entry(13409, List.of("status", "reviewed_at", "reviewer_name")),
            entry(13411, List.of("status")),
            entry(17003, List.of("max_quantity")),
            entry(17004, List.of("state", "invalid_reason")),
            entry(18003, List.of("available")),
            entry(18004, List.of("current_price")),
            entry(18006, List.of("pending_count", "limit")),
            entry(18007, List.of("unconfirmed_sku_ids")),
            entry(18011, List.of("problem_items")),
            entry(18413, List.of("complete_method")),
            entry(19003, List.of("items")),
            entry(21004, List.of("max_amount")),
            entry(21005, List.of("max_qty")),
            entry(21009, List.of("active_aftersale_no")),
            entry(22001, List.of("record_nos")),
            entry(22002, List.of("shop_ids")),
            entry(22409, List.of("record_nos")),
            entry(25001, List.of("name", "range_text", "min_value", "max_value", "unit")),
            entry(25409, List.of("current_value")),
            entry(26001, List.of("allowed", "formats", "kind_name")),
            entry(26002, List.of("max_size", "max_mb", "kind_name")),
            entry(26003, List.of("min_px", "width", "height")),
            entry(26004, List.of("min_px", "width", "height")),
            entry(26005, List.of("max_minutes", "duration_sec")),
            entry(26007, List.of("file_id")),
            entry(50000, List.of("failed_step")));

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
    @DisplayName("data 键集合与 api.md 2.5 逐码一致：列出的码键集合与顺序相同，未列出的码无键")
    void dataKeysMatchSection25() {
        Map<Integer, List<String>> actual = new TreeMap<>();
        for (ErrorCode errorCode : ErrorCode.values()) {
            if (!errorCode.getDataKeys().isEmpty()) {
                actual.put(errorCode.getCode(), new ArrayList<>(errorCode.getDataKeys()));
            }
        }

        assertThat(actual).isEqualTo(new TreeMap<>(SECTION_2_5));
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
        return codes;
    }
}
