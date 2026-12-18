package com.inkstone.architecture.fixture.compliant.product.dto;

import com.inkstone.common.money.MoneyInput;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 合规：列表、Map 值、数组、两层嵌套与互相引用的子结构中，金额都标注 @MoneyInput。 */
public record SaveSkusRequest(
        List<SkuInput> skus, Map<String, SkuInput> skuByCode, SkuInput[] extras, Shipment shipment, Node node) {

    public record Shipment(String note, Fee fee) {}

    public record Fee(@MoneyInput BigDecimal amount) {}

    public record Node(String label, List<Link> links) {}

    public record Link(Node back, @MoneyInput BigDecimal amount) {}
}
