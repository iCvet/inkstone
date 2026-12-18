package com.inkstone.product.domain;

/** 商品详情的可编辑范围（api/product.md API-071 {@code editable_scope}）。 */
public enum EditableScope {
    /** 草稿、在售、已下架、违规下架：全部字段。 */
    ALL,
    /** 已锁定、已售出：只能改商品描述。 */
    DESCRIPTION_ONLY;

    public static EditableScope of(ProductStatus status) {
        return MerchantProductRules.isDescriptionOnly(status) ? DESCRIPTION_ONLY : ALL;
    }
}
