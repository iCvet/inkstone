package com.inkstone.fulfillment.domain;

import com.inkstone.common.dict.DictEnum;

/** 物流轨迹节点（database.md 5.11 `ful_trace.node`；已签收不改变订单状态）。 */
public enum TraceNode implements DictEnum {
    COLLECTED("已揽收"),
    IN_TRANSIT("运输中"),
    ARRIVED_CITY("到达目的城市"),
    DELIVERING("派送中"),
    SIGNED("已签收");

    private final String label;

    TraceNode(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
