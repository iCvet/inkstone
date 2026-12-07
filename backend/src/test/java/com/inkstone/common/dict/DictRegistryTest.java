package com.inkstone.common.dict;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 公共字典数据源（API-395 的数据来源）。 */
class DictRegistryTest {

    enum Color implements DictEnum {
        RED("红"),
        BLUE("蓝") {
            @Override
            public Map<String, Object> extra() {
                return Map.of("hint", "冷色");
            }
        };

        private final String label;

        Color(String label) {
            this.label = label;
        }

        @Override
        public String label() {
            return label;
        }
    }

    enum Size implements DictEnum {
        SMALL;

        @Override
        public String label() {
            return "小";
        }
    }

    @Test
    @DisplayName("汇总各模块字典：编码、中文名、从 1 开始的展示顺序、附加文字")
    void collectsEntries() {
        DictRegistry registry = new DictRegistry(
                List.of(() -> Map.of("COLOR", List.of(Color.values())), () -> Map.of("SIZE", List.of(Size.values()))));

        assertThat(registry.types()).containsExactlyInAnyOrder("COLOR", "SIZE");
        assertThat(registry.all().get("COLOR"))
                .containsExactly(
                        new DictEntry("RED", "红", 1, Map.of()), new DictEntry("BLUE", "蓝", 2, Map.of("hint", "冷色")));
    }

    @Test
    @DisplayName("全部字典按类型名排序，与登记顺序无关")
    void sortedByType() {
        DictContributor sizeAndColor = () -> Map.of("SIZE", List.of(Size.values()), "COLOR", List.of(Color.values()));
        DictContributor alpha = () -> Map.of("ALPHA", List.of(Size.values()));

        assertThat(new DictRegistry(List.of(sizeAndColor, alpha)).all().keySet())
                .containsExactly("ALPHA", "COLOR", "SIZE");
        assertThat(new DictRegistry(List.of(alpha, sizeAndColor)).types()).containsExactly("ALPHA", "COLOR", "SIZE");
    }

    @Test
    @DisplayName("按类型选取：保持请求顺序，未登记的类型不返回")
    void selectsRequestedTypes() {
        DictRegistry registry = new DictRegistry(
                List.of(() -> Map.of("COLOR", List.of(Color.values())), () -> Map.of("SIZE", List.of(Size.values()))));

        assertThat(registry.select(List.of("SIZE", "UNKNOWN", "COLOR")).keySet())
                .containsExactly("SIZE", "COLOR");
    }

    @Test
    @DisplayName("同一字典类型重复登记时启动失败")
    void rejectsDuplicateType() {
        List<DictContributor> contributors =
                List.of(() -> Map.of("COLOR", List.of(Color.values())), () -> Map.of("COLOR", List.of(Size.values())));

        assertThatThrownBy(() -> new DictRegistry(contributors))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("COLOR");
    }

    @Test
    @DisplayName("字典只读")
    void unmodifiable() {
        DictRegistry registry = new DictRegistry(List.of(() -> Map.of("SIZE", List.of(Size.values()))));

        assertThatThrownBy(() -> registry.all().put("X", List.of())).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> registry.all().get("SIZE").add(null))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
