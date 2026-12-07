package com.inkstone.fulfillment.dto;

import com.inkstone.fulfillment.domain.ExpressCompany;
import com.inkstone.fulfillment.domain.TraceNode;
import com.inkstone.fulfillment.domain.TraceState;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * 物流轨迹（api/fulfillment.md 4.2）：API-255、API-256、运营只读、导购订单卡片。
 *
 * @param traces 轨迹节点，按时间倒序（最上方为最新，REQ-032-AC1）
 * @param latestNode 最新节点；无轨迹为 null
 */
public record LogisticsTrace(
        ExpressCompany expressCompany,
        String expressCompanyName,
        String trackingNo,
        OffsetDateTime shippedAt,
        TraceState traceState,
        List<Item> traces,
        TraceNode latestNode,
        OffsetDateTime latestNodeAt) {

    /** 轨迹节点。 */
    public record Item(TraceNode node, String description, OffsetDateTime occurredAt) {}

    /** 由运单与轨迹节点组装：节点按时间倒序，无节点时为「商家已发货，等待揽收」。 */
    public static LogisticsTrace of(ShipmentWaybill waybill, OffsetDateTime shippedAt, List<Item> items) {
        List<Item> sorted = items.stream()
                .sorted(Comparator.comparing(Item::occurredAt).reversed())
                .toList();
        Item latest = sorted.isEmpty() ? null : sorted.getFirst();
        return new LogisticsTrace(
                waybill.expressCompany(),
                waybill.expressCompanyName(),
                waybill.trackingNo(),
                shippedAt,
                sorted.isEmpty() ? TraceState.NO_NODES : TraceState.HAS_NODES,
                sorted,
                latest == null ? null : latest.node(),
                latest == null ? null : latest.occurredAt());
    }
}
