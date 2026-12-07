package com.inkstone.architecture.fixture.compliant.trade.controller;

import com.inkstone.architecture.fixture.compliant.trade.dto.CreateOrderRequest;
import com.inkstone.architecture.fixture.compliant.trade.dto.OrderDetailResponse;
import com.inkstone.architecture.fixture.compliant.trade.dto.RefundRequest;
import com.inkstone.architecture.fixture.compliant.trade.service.OrderService;
import com.inkstone.common.money.MoneyInput;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 合规：controller 只调本模块 service、使用本模块 dto；查询金额用 @RequestParam + @MoneyInput，金额 DTO 作 @RequestBody。 */
@RestController
public class BuyerOrderController {
    OrderService orderService;
    OrderDetailResponse response;

    @GetMapping("/orders")
    public void list(@RequestParam("min_price") @MoneyInput BigDecimal minPrice) {}

    @PostMapping("/orders")
    public void create(@RequestBody CreateOrderRequest request) {}

    @PostMapping("/orders/refund")
    public void refund(@RequestBody RefundRequest request) {}

    /** 非处理方法的 BigDecimal 参数不受查询金额规则约束。 */
    BigDecimal half(BigDecimal amount) {
        return amount;
    }
}
