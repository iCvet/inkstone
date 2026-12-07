package com.inkstone.shop.domain;

import com.inkstone.common.dict.DictEnum;

/** 客服在线偏好（database.md 5.2 `shop.cs_online_pref`）。 */
public enum CsOnlinePref implements DictEnum {
    ONLINE("在线"),
    OFFLINE("离线");

    private final String label;

    CsOnlinePref(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
