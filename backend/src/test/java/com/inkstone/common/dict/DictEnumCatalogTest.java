package com.inkstone.common.dict;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 枚举字典总表（database.md 第 5 节）：生产代码中全部 {@link DictEnum} 的编码唯一、中文名非空，且每个编码都在设计文档中以代码样式出现
 * （防止拼写偏离设计）。
 */
class DictEnumCatalogTest {

    /** 测试在 backend/ 目录下运行，设计文档位于仓库根目录的 docs/。 */
    private static final Path DESIGN_DIR = Path.of("..", "docs", "03-design");

    private static final Pattern CODE_SPAN = Pattern.compile("`([^`]+)`");

    private static List<Class<? extends DictEnum>> dictEnums;

    @BeforeAll
    static void scan() {
        dictEnums = new ArrayList<>();
        for (JavaClass javaClass : new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.inkstone")) {
            if (javaClass.isEnum() && javaClass.isAssignableTo(DictEnum.class)) {
                dictEnums.add(javaClass.reflect().asSubclass(DictEnum.class));
            }
        }
    }

    @Test
    @DisplayName("字典枚举按模块放置，数量与 database.md 第 5 节相当")
    void foundEnums() {
        assertThat(dictEnums).hasSizeGreaterThan(70);
    }

    @Test
    @DisplayName("每个字典枚举：编码唯一、中文名非空")
    void codesUniqueAndLabelled() {
        for (Class<? extends DictEnum> type : dictEnums) {
            Set<String> codes = new HashSet<>();
            for (DictEnum value : type.getEnumConstants()) {
                assertThat(codes.add(value.code()))
                        .as("%s 编码重复：%s", type, value.code())
                        .isTrue();
                assertThat(value.label())
                        .as("%s.%s 中文名", type.getSimpleName(), value)
                        .isNotBlank();
                assertThat(value.extra()).isNotNull();
            }
        }
    }

    @Test
    @DisplayName("每个编码都在设计文档中出现（database.md 第 5 节与接口分册）")
    void codesAppearInDesignDocs() throws IOException {
        Set<String> documented = documentedCodes();
        Map<String, List<String>> missing = new TreeMap<>();
        for (Class<? extends DictEnum> type : dictEnums) {
            for (DictEnum value : type.getEnumConstants()) {
                if (!documented.contains(value.code())) {
                    missing.computeIfAbsent(type.getName(), k -> new ArrayList<>())
                            .add(value.code());
                }
            }
        }
        assertThat(missing).as("设计文档中找不到的编码").isEmpty();
    }

    private static Set<String> documentedCodes() throws IOException {
        Set<String> codes = new HashSet<>();
        try (Stream<Path> files = Files.walk(DESIGN_DIR)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".md")).toList()) {
                // 逐行配对反引号，避免代码块围栏打乱配对
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    Matcher matcher = CODE_SPAN.matcher(line);
                    while (matcher.find()) {
                        // 「`A / B`」写在同一代码样式内的少数写法也拆开
                        for (String token : matcher.group(1).split("[\\s/,，、=]+")) {
                            codes.add(token);
                        }
                    }
                }
            }
        }
        return codes;
    }
}
