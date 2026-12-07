package com.inkstone.fulfillment.domain;

import com.inkstone.common.dict.DictEnum;

/** 物流轨迹状态（api/fulfillment.md 4.2 `trace_state`）。 */
public enum TraceState implements DictEnum {
    HAS_NODES("有轨迹"),
    NO_NODES("商家已发货，等待揽收");

    private final String label;

    TraceState(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
