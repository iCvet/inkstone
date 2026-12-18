package com.inkstone.architecture.fixture.violation.product.dto;

import java.math.BigDecimal;

/** 违规（请求金额 b）的父类：金额字段漏标 @MoneyInput，经子类请求继承后可达。 */
public abstract class BasePriceForm {

    private BigDecimal price;

    public BigDecimal getPrice() {
        return price;
    }
}
