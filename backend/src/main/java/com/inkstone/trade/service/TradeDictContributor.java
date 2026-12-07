package com.inkstone.trade.service;

import com.inkstone.common.dict.DictContributor;
import com.inkstone.common.dict.DictEnum;
import com.inkstone.trade.domain.CancelReason;
import com.inkstone.trade.domain.OrderStatus;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 订单模块登记的公共字典（API-395，database.md 5.9）。 */
@Component
public class TradeDictContributor implements DictContributor {

    @Override
    public Map<String, List<? extends DictEnum>> dicts() {
        return Map.of(
                "ORDER_STATUS", List.of(OrderStatus.values()),
                "CANCEL_REASON", List.of(CancelReason.values()));
    }
}
