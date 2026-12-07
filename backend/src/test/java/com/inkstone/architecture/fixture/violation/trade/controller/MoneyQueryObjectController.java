package com.inkstone.architecture.fixture.violation.trade.controller;

import com.inkstone.common.money.MoneyInput;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;

/** 违规（查询金额 d）：带 @MoneyInput 字段的类作查询对象（未带 @RequestBody），注解对表单绑定无效。 */
public class MoneyQueryObjectController {

    public record Query(String keyword, @MoneyInput BigDecimal minPrice) {}

    @GetMapping("/products")
    public void search(Query query) {}
}
