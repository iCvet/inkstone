package com.inkstone.architecture.fixture.compliant.product.dto;

import com.inkstone.common.money.MoneyInput;
import java.math.BigDecimal;

/** 合规：被多个请求复用的顶层子结构以 Input 结尾，金额标注 @MoneyInput。 */
public record SkuInput(@MoneyInput BigDecimal price, Integer stock) {}
