package com.inkstone.common.dict;

/**
 * 商品类目（database.md 5.3 `prd_product.category`，固定三类）。product 的商品与 shop 的入驻主营类目
 * （`shop_application.main_categories`）共用；shop 位于 product 下层，因此下移到 common/dict（architecture.md V1.5 3.2、13.12）。
 * 字典类型 {@code PRODUCT_CATEGORY} 仍由 product 登记，石种与类目的适用关系（{@code StoneType}）仍在 product。
 */
public enum ProductCategory implements DictEnum {
    INKSTONE("砚台"),
    TEA_TRAY("石茶盘（茶海）"),
    ORNAMENT("案头摆件");

    private final String label;

    ProductCategory(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
