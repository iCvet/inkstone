package com.inkstone.architecture.fixture.compliant.trade.dto;

import com.inkstone.common.money.MoneyInput;
import java.math.BigDecimal;
import java.util.List;

/** 合规：请求 DTO 嵌套类中的金额同样标注 @MoneyInput。 */
public record CreateOrderRequest(List<Item> items) {

    public record Item(Long skuId, @MoneyInput BigDecimal expectedPrice) {}
}
