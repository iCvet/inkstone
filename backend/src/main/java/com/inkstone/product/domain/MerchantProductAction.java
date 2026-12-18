package com.inkstone.product.domain;

/** 商家对商品的写操作（api/product.md 1 节状态表的列）。 */
public enum MerchantProductAction {
    /** API-073 保存编辑（整体更新）。 */
    EDIT,
    /** API-074 仅修改商品描述。 */
    EDIT_DESCRIPTION,
    /** API-075 上架。 */
    LIST,
    /** API-076 下架。 */
    DELIST,
    /** API-077 删除。 */
    DELETE
}
