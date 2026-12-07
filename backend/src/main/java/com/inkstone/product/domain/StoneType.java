package com.inkstone.product.domain;

import com.inkstone.common.dict.DictEnum;
import com.inkstone.common.dict.ProductCategory;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 石种（database.md 5.3 `prd_product.stone_type`）：砚台可选 DUAN、SHE、TAO、CHENGNI、OTHER；石茶盘可选 WUJIN、DUAN、SHE、
 * OTHER；案头摆件不用此字段。{@code OTHER} 时另存名称。搜索筛选（REQ-006）使用同一编码。
 */
public enum StoneType implements DictEnum {
    DUAN("端石", EnumSet.of(ProductCategory.INKSTONE, ProductCategory.TEA_TRAY)),
    SHE("歙石", EnumSet.of(ProductCategory.INKSTONE, ProductCategory.TEA_TRAY)),
    TAO("洮河石", EnumSet.of(ProductCategory.INKSTONE)),
    CHENGNI("澄泥", EnumSet.of(ProductCategory.INKSTONE)),
    WUJIN("乌金石", EnumSet.of(ProductCategory.TEA_TRAY)),
    OTHER("其他", EnumSet.of(ProductCategory.INKSTONE, ProductCategory.TEA_TRAY));

    private final String label;
    private final Set<ProductCategory> allowedCategories;

    StoneType(String label, Set<ProductCategory> allowedCategories) {
        this.label = label;
        this.allowedCategories = allowedCategories;
    }

    @Override
    public String label() {
        return label;
    }

    /** 该石种可用于给定类目。 */
    public boolean isAllowedFor(ProductCategory category) {
        return allowedCategories.contains(category);
    }

    /** 公共字典附加 {@code allowed_categories}（API-395）：按类目声明顺序。 */
    @Override
    public Map<String, Object> extra() {
        List<String> codes =
                allowedCategories.stream().map(ProductCategory::code).toList();
        return Map.of("allowed_categories", codes);
    }
}
