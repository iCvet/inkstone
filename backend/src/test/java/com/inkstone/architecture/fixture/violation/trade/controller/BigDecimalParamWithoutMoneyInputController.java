package com.inkstone.architecture.fixture.violation.trade.controller;

import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** 违规（查询金额 c）：BigDecimal 查询参数未标注 @MoneyInput，"1e3"、"-1" 会被默认绑定接受。 */
public class BigDecimalParamWithoutMoneyInputController {

    @GetMapping("/products")
    public void list(@RequestParam("min_price") BigDecimal minPrice) {}
}
