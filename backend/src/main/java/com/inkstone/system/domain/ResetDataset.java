package com.inkstone.system.domain;

import com.inkstone.common.dict.DictEnum;

/** API-397 重置的数据集（api/system.md）：{@code BASE} 只执行 base 种子；{@code DEMO} 在 base 之后再执行 demo 种子。 */
public enum ResetDataset implements DictEnum {
    BASE("仅 base 种子"),
    DEMO("base 与 demo 种子");

    private final String label;

    ResetDataset(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
