package com.inkstone.product.service;

import com.inkstone.common.dict.DictContributor;
import com.inkstone.common.dict.DictEnum;
import com.inkstone.product.domain.DrainageType;
import com.inkstone.product.domain.ProductCategory;
import com.inkstone.product.domain.ProductStatus;
import com.inkstone.product.domain.ProductType;
import com.inkstone.product.domain.StoneType;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 商品模块登记的公共字典（API-395，database.md 5.3）。 */
@Component
public class ProductDictContributor implements DictContributor {

    @Override
    public Map<String, List<? extends DictEnum>> dicts() {
        return Map.of(
                "PRODUCT_CATEGORY", List.of(ProductCategory.values()),
                "PRODUCT_TYPE", List.of(ProductType.values()),
                "PRODUCT_STATUS", List.of(ProductStatus.values()),
                "STONE_TYPE", List.of(StoneType.values()),
                "DRAINAGE_TYPE", List.of(DrainageType.values()));
    }
}
