package com.inkstone.aftersale.service;

import com.inkstone.aftersale.domain.AftersaleReason;
import com.inkstone.aftersale.domain.AftersaleStatus;
import com.inkstone.aftersale.domain.AftersaleType;
import com.inkstone.common.dict.DictContributor;
import com.inkstone.common.dict.DictEnum;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 售后模块登记的公共字典（API-395，database.md 5.12）。 */
@Component
public class AftersaleDictContributor implements DictContributor {

    @Override
    public Map<String, List<? extends DictEnum>> dicts() {
        return Map.of(
                "AFTERSALE_TYPE", List.of(AftersaleType.values()),
                "AFTERSALE_STATUS", List.of(AftersaleStatus.values()),
                "AFTERSALE_REASON", List.of(AftersaleReason.values()));
    }
}
