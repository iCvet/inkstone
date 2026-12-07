package com.inkstone.shop.service;

import com.inkstone.common.dict.DictContributor;
import com.inkstone.common.dict.DictEnum;
import com.inkstone.shop.domain.ApplicationStatus;
import com.inkstone.shop.domain.EntityType;
import com.inkstone.shop.domain.ShopStatus;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 店铺模块登记的公共字典（API-395，database.md 5.2）。 */
@Component
public class ShopDictContributor implements DictContributor {

    @Override
    public Map<String, List<? extends DictEnum>> dicts() {
        return Map.of(
                "SHOP_STATUS", List.of(ShopStatus.values()),
                "APPLICATION_STATUS", List.of(ApplicationStatus.values()),
                "ENTITY_TYPE", List.of(EntityType.values()));
    }
}
