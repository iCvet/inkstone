package com.inkstone.trade.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.inkstone.system.dto.OperationRecord;
import com.inkstone.trade.port.OrderViewBlock;
import java.util.List;
import java.util.Optional;

/**
 * 订单详情（api/trade.md 4.4）：买家详情、商家详情、运营监管详情共用，按视图取舍字段（1.2.2）。{@code payment}、{@code return_backs}、
 * {@code shipment}、{@code aftersales}、{@code settlement} 由上层模块经 {@link com.inkstone.trade.port.OrderViewContributor} 提供。
 *
 * <p>只在商家、运营视图出现的字段（{@code buyer}、{@code settlement}、{@code operation_records}）在买家视图中为 Java {@code null}，
 * 序列化时不输出；{@code settlement} 在后台视图中可能为 JSON null，用 {@code Optional.empty()} 表示。
 *
 * @param header 订单摘要字段，JSON 中展开
 * @param items 完整订单商品快照
 * @param payment 支付信息；未支付为 null
 * @param aftersales 该订单全部售后单，按申请时间倒序（S2）
 * @param settlement 结算记录摘要（S2）
 * @param operationRecords 操作记录，时间倒序
 */
public record OrderDetail(
        @JsonUnwrapped OrderHeader header,
        List<OrderItemSnapshot> items,
        ReceiverInfo receiver,
        @JsonInclude(JsonInclude.Include.NON_NULL) BuyerBrief buyer,
        String buyerRemark,
        OrderAmounts amounts,
        OrderViewBlock.Payment payment,
        List<OrderViewBlock.ReturnBack> returnBacks,
        OrderViewBlock.Shipment shipment,
        List<OrderViewBlock.Aftersale> aftersales,
        @JsonInclude(JsonInclude.Include.NON_NULL) Optional<OrderViewBlock.Settlement> settlement,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<OperationRecord> operationRecords) {}
