package com.inkstone.common.dict;

import java.util.Map;

/**
 * 公共字典条目（API-395 响应 {@code dicts.<类型>[]}）。
 *
 * @param code 编码
 * @param label 中文名
 * @param sort 展示顺序，从 1 开始
 * @param extra 附加展示文字（如取消原因的 {@code buyer_label} / {@code merchant_label}）
 */
public record DictEntry(String code, String label, int sort, Map<String, Object> extra) {

    public DictEntry {
        extra = Map.copyOf(extra);
    }
}
