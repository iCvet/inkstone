package com.inkstone.common.dict;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 公共字典（API-395）登记的类型与 api/system.md「支持的字典类型」逐项一致；条目内容取自各模块枚举。 */
class DictContributorsTest {

    private static final Path SYSTEM_API = Path.of("..", "docs", "03-design", "api", "system.md");

    private static DictRegistry registry;

    @BeforeAll
    static void collect() throws ReflectiveOperationException {
        List<DictContributor> contributors = new ArrayList<>();
        for (JavaClass javaClass : new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.inkstone")) {
            if (!javaClass.isInterface() && javaClass.isAssignableTo(DictContributor.class)) {
                try {
                    contributors.add((DictContributor)
                            javaClass.reflect().getDeclaredConstructor().newInstance());
                } catch (InvocationTargetException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        registry = new DictRegistry(contributors);
    }

    @Test
    @DisplayName("字典类型 = api/system.md API-395 支持的 24 个类型")
    void typesMatchDesign() throws IOException {
        Set<String> documented = documentedTypes();

        assertThat(documented).hasSize(24);
        assertThat(registry.types()).containsExactlyInAnyOrderElementsOf(documented);
    }

    @Test
    @DisplayName("条目按声明顺序编号，取值为编码与中文名")
    void entriesFromEnums() {
        Map<String, List<DictEntry>> dicts = registry.all();

        assertThat(dicts.get("PRODUCT_CATEGORY"))
                .extracting(DictEntry::code, DictEntry::label, DictEntry::sort)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("INKSTONE", "砚台", 1),
                        org.assertj.core.groups.Tuple.tuple("TEA_TRAY", "石茶盘（茶海）", 2),
                        org.assertj.core.groups.Tuple.tuple("ORNAMENT", "案头摆件", 3));
        assertThat(dicts.get("KNOWLEDGE_CATEGORY")).hasSize(9);
        assertThat(dicts.get("KNOWLEDGE_CATEGORY").get(0).code()).isEqualTo("ORIGIN");
        assertThat(dicts.get("KNOWLEDGE_CATEGORY").get(8).code()).isEqualTo("HISTORY");
    }

    @Test
    @DisplayName("附加展示文字：取消原因三端写法、审核要点全文、石种可选类目")
    void extras() {
        Map<String, List<DictEntry>> dicts = registry.all();

        assertThat(dicts.get("CANCEL_REASON").get(0).extra())
                .containsEntry("buyer_label", "不想买了")
                .containsEntry("merchant_label", "买家取消 · 不想买了");
        assertThat(dicts.get("ARCHIVE_CHECKPOINT").get(0).extra())
                .containsEntry("full_text", "内容与商品实物图、类目属性一致（如石种、题材）");
        assertThat(dicts.get("STONE_TYPE").get(4).extra()).containsEntry("allowed_categories", List.of("TEA_TRAY"));
        assertThat(dicts.get("ORDER_STATUS").get(0).extra()).isEmpty();
    }

    private static Set<String> documentedTypes() throws IOException {
        String doc = Files.readString(SYSTEM_API, StandardCharsets.UTF_8);
        Matcher line = Pattern.compile("支持的字典类型：(.+)").matcher(doc);
        assertThat(line.find()).as("api/system.md API-395 支持的字典类型").isTrue();
        Set<String> types = new LinkedHashSet<>();
        Matcher code = Pattern.compile("`([A-Z_]+)`").matcher(line.group(1));
        while (code.find()) {
            types.add(code.group(1));
        }
        return types;
    }
}
