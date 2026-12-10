package com.inkstone.system.service;

import com.inkstone.common.dict.DictEntry;
import com.inkstone.common.dict.DictRegistry;
import com.inkstone.common.error.BizException;
import com.inkstone.common.error.FieldErrorItem;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/** 公共字典查询（API-395）：枚举编码与中文名，数据源为各模块登记到 {@link DictRegistry} 的字典。 */
@Service
public class DictQueryService {

    private final DictRegistry registry;

    public DictQueryService(DictRegistry registry) {
        this.registry = registry;
    }

    /**
     * @param types 逗号分隔的字典类型；null 或空白返回全部
     * @throws BizException 40001（{@code types}，{@code INVALID_ENUM}）：任一类型不在白名单（R1）
     */
    public Map<String, List<DictEntry>> select(String types) {
        if (types == null || types.isBlank()) {
            return registry.all();
        }
        Set<String> requested = new LinkedHashSet<>();
        for (String type : types.split(",", -1)) {
            String trimmed = type.strip();
            if (!registry.types().contains(trimmed)) {
                throw BizException.invalidField("types", FieldErrorItem.INVALID_ENUM, FieldErrorItem.MESSAGE_INVALID);
            }
            requested.add(trimmed);
        }
        return registry.select(requested);
    }
}
