package com.inkstone.system.domain;

import com.fasterxml.jackson.annotation.JsonValue;
import com.inkstone.common.dict.DictEnum;

/**
 * 业务参数编码（database.md 5.16 `sys_param.code`）：只含存放在 {@code sys_param} 的参数；P-10～P-18 为技术配置，只读展示，不在本枚举。
 * 编码含连字符，JSON 与库中取值为 {@link #code()}。
 */
public enum ParamCode implements DictEnum {
    P01("P-01", "支付时限"),
    P02("P-02", "自动确认收货"),
    P03("P-03", "售后申请期限"),
    P04("P-04", "商家处理售后时限"),
    P05("P-05", "买家寄回时限"),
    P06("P-06", "商家确认收货时限"),
    P08("P-08", "佣金比例"),
    P09("P-09", "待支付订单上限");

    private final String code;
    private final String label;

    ParamCode(String code, String label) {
        this.code = code;
        this.label = label;
    }

    @JsonValue
    @Override
    public String code() {
        return code;
    }

    @Override
    public String label() {
        return label;
    }
}
