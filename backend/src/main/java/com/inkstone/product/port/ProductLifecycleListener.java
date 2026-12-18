package com.inkstone.product.port;

import com.inkstone.product.domain.ProductStatus;

/**
 * 监听端口（architecture.md 3.2）：商品上架、下架、删除等状态变化后，在<b>同一事务内</b>同步通知上层模块——culture（删除时档案版本转已作废
 * / 已失效，4.2.7）、knowledge（刷新知识库可见快照，REQ-014 规则 3）。实现方抛出异常时整个操作回滚。
 */
public interface ProductLifecycleListener {

    /** 商品状态已由 {@code from} 变为 {@code to}（条件更新已成功）。 */
    void onStatusChanged(long productId, ProductStatus from, ProductStatus to);
}
