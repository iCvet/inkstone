package com.inkstone.fulfillment.domain;

import com.inkstone.common.dict.DictEnum;

/** 快递公司（database.md 5.1 `ful_shipment.express_company`、`as_aftersale.return_express_company`；OTHER 时另存名称）。 */
public enum ExpressCompany implements DictEnum {
    SF("顺丰速运"),
    JD("京东物流"),
    EMS("中国邮政 EMS"),
    ZTO("中通"),
    YTO("圆通"),
    YUNDA("韵达"),
    STO("申通"),
    JT("极兔"),
    OTHER("其他");

    private final String label;

    ExpressCompany(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
