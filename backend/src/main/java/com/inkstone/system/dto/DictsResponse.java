package com.inkstone.system.dto;

import com.inkstone.common.dict.DictEntry;
import java.util.List;
import java.util.Map;

/**
 * API-395 公共字典响应：{@code { "dicts": { "<类型>": [ { "code", "label", "sort", "extra" } ] } }}（api/system.md）。
 *
 * @param dicts 字典类型 → 条目（按展示顺序）
 */
public record DictsResponse(Map<String, List<DictEntry>> dicts) {}
