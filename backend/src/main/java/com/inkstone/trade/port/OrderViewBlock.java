package com.inkstone.trade.port;

/**
 * 订单详情 / 列表中由上层模块提供的区块（api/trade.md 1.2.3）。trade 只依赖这些标记接口，具体结构在各上层模块的 dto 中实现，
 * 序列化按运行时类型输出，DTO 不反向依赖上层模块。
 */
public interface OrderViewBlock {

    /** 支付信息（payment {@code PaymentBrief}）。 */
    interface Payment extends OrderViewBlock {}

    /** 异常款项退回（payment {@code ReturnBackBrief}）。 */
    interface ReturnBack extends OrderViewBlock {}

    /** 发货信息（fulfillment {@code ShipmentInfo}）。 */
    interface Shipment extends OrderViewBlock {}

    /** 售后记录（aftersale {@code AftersaleSummary}）。 */
    interface Aftersale extends OrderViewBlock {}

    /** 进行中售后摘要（aftersale {@code ActiveAftersaleBrief}，商家订单列表 {@code active_aftersale}）。 */
    interface ActiveAftersale extends OrderViewBlock {}

    /** 结算记录摘要（settlement {@code SettlementBrief}）。 */
    interface Settlement extends OrderViewBlock {}
}
