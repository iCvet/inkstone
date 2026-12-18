package com.inkstone.architecture.fixture.violation.product.dto;

/** 违规（请求金额 b）：金额字段继承自父类（{@code InheritedPriceRequest（继承 BasePriceForm）.price}）。 */
public class InheritedPriceRequest extends BasePriceForm {

    private Long productId;

    public Long getProductId() {
        return productId;
    }
}
