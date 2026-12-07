package com.inkstone.fulfillment.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.inkstone.fulfillment.domain.ShipDisabledReason;
import com.inkstone.trade.dto.BuyerBrief;
import com.inkstone.trade.dto.OrderSummary;
import com.inkstone.trade.port.OrderViewBlock;

/**
 * 商家订单列表项（api/fulfillment.md 4.3）：{@code OrderSummary} 全部字段（展开）另加以下字段。
 *
 * @param receiverRegion 「省 市 区县」（只到区县，NFR-008）
 * @param activeAftersale 进行中售后 {@code {aftersale_no, aftersale_type, status}}（由 aftersale 经订单读端口提供）；没有为 null
 * @param shipmentBrief 已发货时的快递公司与运单号；未发货为 null
 * @param canShip 待发货且无进行中仅退款售后
 */
public record MerchantOrderListItem(
        @JsonUnwrapped OrderSummary summary,
        BuyerBrief buyer,
        String receiverRegion,
        OrderViewBlock.ActiveAftersale activeAftersale,
        ShipmentWaybill shipmentBrief,
        Boolean canShip,
        ShipDisabledReason shipDisabledReason) {}
