package com.inkstone.settlement.service;

import com.inkstone.common.dict.DictContributor;
import com.inkstone.common.dict.DictEnum;
import com.inkstone.settlement.domain.SettlementStatus;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 结算模块登记的公共字典（API-395，database.md 5.13）。 */
@Component
public class SettlementDictContributor implements DictContributor {

    @Override
    public Map<String, List<? extends DictEnum>> dicts() {
        return Map.of("SETTLEMENT_STATUS", List.of(SettlementStatus.values()));
    }
}
