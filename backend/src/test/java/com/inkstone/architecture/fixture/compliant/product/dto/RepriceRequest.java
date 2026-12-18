package com.inkstone.architecture.fixture.compliant.product.dto;

/** 合规：继承的金额字段已标注 @MoneyInput。 */
public class RepriceRequest extends MarkedPriceForm {

    private Long productId;

    public Long getProductId() {
        return productId;
    }
}
