package com.inkstone.architecture.fixture.compliant.product.controller;

import com.inkstone.architecture.fixture.compliant.product.dto.SaveSkusRequest;
import com.inkstone.architecture.fixture.compliant.product.service.SkuService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** 合规：可达金额的请求体作 @RequestBody 且类型以 Request 结尾；路径参数不可达金额。 */
@RestController
public class MerchantSkuController {
    SkuService skuService;

    @PutMapping("/products/{product_id}/skus")
    public void save(@PathVariable("product_id") Long productId, @RequestBody SaveSkusRequest request) {}
}
