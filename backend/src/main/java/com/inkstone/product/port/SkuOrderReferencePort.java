package com.inkstone.product.port;

import java.util.Collection;
import java.util.Set;

/**
 * 只读端口（architecture.md 3.2）：SKU 是否被待支付、待发货、已发货订单引用（REQ-009 规则 6；被引用的 SKU 与规格值不能删除），由 trade
 * 实现。trade 尚未实现时视为都未被引用。
 */
public interface SkuOrderReferencePort {

    /**
     * 按 ID 批量判断。
     *
     * @return {@code skuIds} 中被未完成订单引用的 SKU
     */
    Set<Long> findReferencedSkuIds(Collection<Long> skuIds);
}
