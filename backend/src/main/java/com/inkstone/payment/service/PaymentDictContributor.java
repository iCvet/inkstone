package com.inkstone.payment.service;

import com.inkstone.common.dict.DictContributor;
import com.inkstone.common.dict.DictEnum;
import com.inkstone.payment.domain.PayChannel;
import com.inkstone.payment.domain.ReturnBackReason;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 支付模块登记的公共字典（API-395，database.md 5.10）。 */
@Component
public class PaymentDictContributor implements DictContributor {

    @Override
    public Map<String, List<? extends DictEnum>> dicts() {
        return Map.of(
                "PAY_CHANNEL", List.of(PayChannel.values()),
                "RETURN_BACK_REASON", List.of(ReturnBackReason.values()));
    }
}
