package com.inkstone.architecture.fixture.compliant.product.dto;

import com.inkstone.common.money.MoneyInput;
import java.math.BigDecimal;

/** 合规的父类：继承给请求类的金额字段标注 @MoneyInput。 */
public abstract class MarkedPriceForm {

    @MoneyInput
    private BigDecimal price;

    public BigDecimal getPrice() {
        return price;
    }
}
