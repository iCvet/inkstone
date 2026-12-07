package com.inkstone.trade.port;

import java.util.Collection;

/**
 * 订单读模型的只读扩展端口（architecture.md 3.2「只读端口」、api/trade.md 1.2.3）：payment、fulfillment、aftersale、settlement
 * 各自实现，按订单 ID **批量**提供本模块负责的区块（避免列表 N+1）。只读、不改状态，可在事务内或事务外调用。
 */
public interface OrderViewContributor {

    /**
     * 为一批订单提供本模块的区块，写入 {@code blocks}；没有数据的订单不写。
     *
     * @param orderIds 订单 ID
     * @param view 视图（决定字段取舍与脱敏）
     * @param blocks 区块收集器
     */
    void contribute(Collection<Long> orderIds, OrderView view, OrderViewBlocks blocks);
}
