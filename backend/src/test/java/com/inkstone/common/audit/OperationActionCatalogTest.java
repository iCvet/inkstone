package com.inkstone.common.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 操作日志动作与对象类型的对应关系和 database.md 5.17「动作」表逐项一致（「对象」列为空的行沿用上一行）。 */
class OperationActionCatalogTest {

    private static final Path DATABASE_MD = Path.of("..", "docs", "03-design", "database.md");
    private static final Pattern CODE_SPAN = Pattern.compile("`([A-Z_]+)`");

    @Test
    @DisplayName("database.md 5.17 每个动作编码的对象类型与设计一致，且不写日志的 SETTLEMENT_HOLD 不在枚举中")
    void actionTargetTypesMatchDesign() throws IOException {
        Map<OperationAction, OperationTargetType> documented = documentedActions();

        assertThat(documented).hasSize(OperationAction.values().length);
        for (OperationAction action : OperationAction.values()) {
            assertThat(action.targetType()).as(action.name()).isEqualTo(documented.get(action));
        }
    }

    private static Map<OperationAction, OperationTargetType> documentedActions() throws IOException {
        List<String> lines = Files.readAllLines(DATABASE_MD, StandardCharsets.UTF_8);
        int start = lines.indexOf("**动作**：");
        assertThat(start).as("database.md 5.17 动作表").isPositive();
        Map<OperationAction, OperationTargetType> actions = new EnumMap<>(OperationAction.class);
        OperationTargetType current = null;
        for (String line : lines.subList(start + 1, lines.size())) {
            if (line.startsWith("#")) {
                break;
            }
            if (!line.startsWith("|") || line.startsWith("|---") || line.startsWith("| 对象")) {
                continue;
            }
            String[] cells = line.split("\\|", -1);
            String object = cells[1].strip();
            if (!object.isEmpty()) {
                current = OperationTargetType.valueOf(object);
            }
            String codes = cells[2];
            if (codes.contains("~~")) {
                continue;
            }
            Matcher matcher = CODE_SPAN.matcher(codes);
            while (matcher.find()) {
                actions.put(OperationAction.valueOf(matcher.group(1)), current);
            }
        }
        return actions;
    }
}
