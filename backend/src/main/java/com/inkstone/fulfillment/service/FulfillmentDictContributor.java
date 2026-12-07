package com.inkstone.fulfillment.service;

import com.inkstone.common.dict.DictContributor;
import com.inkstone.common.dict.DictEnum;
import com.inkstone.fulfillment.domain.ExpressCompany;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 履约模块登记的公共字典（API-395，database.md 5.1 快递公司）。 */
@Component
public class FulfillmentDictContributor implements DictContributor {

    @Override
    public Map<String, List<? extends DictEnum>> dicts() {
        return Map.of("EXPRESS_COMPANY", List.of(ExpressCompany.values()));
    }
}
