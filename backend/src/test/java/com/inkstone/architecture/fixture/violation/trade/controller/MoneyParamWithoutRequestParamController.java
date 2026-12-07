package com.inkstone.architecture.fixture.violation.trade.controller;

import com.inkstone.common.money.MoneyInput;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;

/** 违规（查询金额 c）：@MoneyInput 参数省略了 @RequestParam，拦截器不会校验。 */
public class MoneyParamWithoutRequestParamController {

    @GetMapping("/products")
    public void list(@MoneyInput BigDecimal minPrice) {}
}
