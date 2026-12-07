package com.inkstone.common.dict;

import java.util.List;
import java.util.Map;

/**
 * 各模块登记本模块对外公开的字典（API-395 的「支持的字典类型」）。字典枚举位于各模块 domain，而公共字典接口在底层的
 * system，因此由各模块实现本接口、由 {@link DictRegistry} 汇总（依赖倒置，不让 system 依赖上层模块）。
 */
public interface DictContributor {

    /** 字典类型（如 {@code ORDER_STATUS}）→ 该字典的全部取值，按展示顺序。 */
    Map<String, List<? extends DictEnum>> dicts();
}
