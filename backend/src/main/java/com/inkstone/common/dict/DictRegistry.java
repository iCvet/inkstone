package com.inkstone.common.dict;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.stereotype.Component;

/**
 * 公共字典的数据源（API-395 在 T-009 暴露）：汇总各模块登记的字典，类型不得重复。
 *
 * <p>全部字典按类型名排序输出，不受各模块登记顺序与 Spring 注入顺序影响，便于响应比对与排查。
 */
@Component
public class DictRegistry {

    private final Map<String, List<DictEntry>> dicts;

    public DictRegistry(List<DictContributor> contributors) {
        Map<String, List<DictEntry>> all = new TreeMap<>();
        for (DictContributor contributor : contributors) {
            contributor.dicts().forEach((type, values) -> {
                if (all.putIfAbsent(type, toEntries(values)) != null) {
                    throw new IllegalStateException("字典类型重复登记：" + type);
                }
            });
        }
        this.dicts = Collections.unmodifiableMap(new LinkedHashMap<>(all));
    }

    /** 已登记的字典类型（API-395 {@code types} 参数的白名单）。 */
    public Set<String> types() {
        return dicts.keySet();
    }

    /** 指定类型的字典；未登记的类型不返回（调用方先按 {@link #types()} 校验）。 */
    public Map<String, List<DictEntry>> select(Collection<String> types) {
        Map<String, List<DictEntry>> selected = new LinkedHashMap<>();
        for (String type : types) {
            List<DictEntry> entries = dicts.get(type);
            if (entries != null) {
                selected.put(type, entries);
            }
        }
        return selected;
    }

    /** 全部字典（按类型名排序）。 */
    public Map<String, List<DictEntry>> all() {
        return dicts;
    }

    private static List<DictEntry> toEntries(List<? extends DictEnum> values) {
        List<DictEntry> entries = new ArrayList<>(values.size());
        for (DictEnum value : values) {
            entries.add(new DictEntry(value.code(), value.label(), entries.size() + 1, value.extra()));
        }
        return List.copyOf(entries);
    }
}
