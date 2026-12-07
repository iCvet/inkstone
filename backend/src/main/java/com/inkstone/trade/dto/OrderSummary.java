package com.inkstone.trade.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import java.util.List;

/**
 * 订单摘要（api/trade.md 4.2）：买家订单列表、导购订单卡片、客服订单卡片、监管订单列表共用；买家专属字段由接口另加。
 *
 * @param header 摘要字段，JSON 中展开
 */
public record OrderSummary(@JsonUnwrapped OrderHeader header, List<OrderItemBrief> items) {}
