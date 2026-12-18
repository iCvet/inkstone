package com.inkstone.architecture.fixture.violation.product.controller;

import java.math.BigDecimal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** 违规（请求金额 d）：@RequestBody 参数类型不以 Request 结尾，绕开了 (b) 的起点，漏标的金额不会被发现。 */
public class RequestBodyNotNamedRequestController {

    public record PriceForm(BigDecimal price) {}

    @PutMapping("/products/price")
    public void updatePrice(@RequestBody PriceForm form) {}
}
