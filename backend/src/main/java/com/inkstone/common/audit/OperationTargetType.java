package com.inkstone.common.audit;

import com.inkstone.common.dict.DictEnum;

/** 操作日志对象类型（database.md 5.17 `sys_operation_log.target_type`）。 */
public enum OperationTargetType implements DictEnum {
    ORDER("订单"),
    AFTERSALE("售后单"),
    PRODUCT("商品"),
    ARCHIVE("文化档案版本"),
    APPLICATION("入驻申请"),
    SETTLEMENT("结算记录"),
    SHOP("店铺"),
    PARAM("业务参数"),
    KNOWLEDGE_ENTRY("通用知识条目"),
    RETURN_BACK("异常款项退回单"),
    GUIDE_FEEDBACK("导购回答反馈");

    private final String label;

    OperationTargetType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
