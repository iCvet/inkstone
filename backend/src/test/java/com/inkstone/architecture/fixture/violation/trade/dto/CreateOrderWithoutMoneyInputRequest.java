package com.inkstone.architecture.fixture.violation.trade.dto;

import java.math.BigDecimal;
import java.util.List;

/** 违规（请求金额 b）：请求 DTO 的嵌套类中 BigDecimal 金额未标注 @MoneyInput。 */
public record CreateOrderWithoutMoneyInputRequest(List<Item> items) {

    public record Item(Long skuId, BigDecimal expectedPrice) {}
}
