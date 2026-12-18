package com.inkstone.architecture.fixture.violation.product.controller;

import com.inkstone.common.money.MoneyInput;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;

/** 违规（请求金额 d）：查询对象本身没有 @MoneyInput 字段，但经字段可达带 @MoneyInput 的类型，未带 @RequestBody。 */
public class ReachableMoneyQueryController {

    public record Query(String keyword, PriceRange range) {}

    public record PriceRange(@MoneyInput BigDecimal min) {}

    @GetMapping("/products/search")
    public void search(Query query) {}
}
