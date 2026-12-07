package com.inkstone.fulfillment.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.aftersale.domain.AftersaleStatus;
import com.inkstone.aftersale.domain.AftersaleType;
import com.inkstone.aftersale.dto.ActiveAftersaleBrief;
import com.inkstone.fulfillment.domain.ExpressCompany;
import com.inkstone.fulfillment.domain.ShipDisabledReason;
import com.inkstone.fulfillment.domain.TraceNode;
import com.inkstone.trade.dto.BuyerBrief;
import com.inkstone.trade.dto.TradeSamples;
import com.inkstone.trade.port.OrderView;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 履约共享结构（api/fulfillment.md 4.1～4.3）。 */
@JsonTest
class FulfillmentSharedJsonTest {

    private static final OffsetDateTime SHIPPED_AT = OffsetDateTime.parse("2026-11-21T14:38:05+08:00");
    private static final ShipmentWaybill SF = new ShipmentWaybill(ExpressCompany.SF, null, "SF1234567890");
    private static final ShipmentWaybill OTHER = new ShipmentWaybill(ExpressCompany.OTHER, "安能物流", "AN0001");

    @Autowired
    private JsonMapper mapper;

    private JsonNode shipment(OrderView view) {
        return mapper.valueToTree(ShipmentInfo.of(
                view,
                OTHER,
                SHIPPED_AT,
                SHIPPED_AT.plusHours(1),
                List.of(new ShipmentInfo.Modification(SHIPPED_AT.plusHours(1), SF, OTHER))));
    }

    @Test
    @DisplayName("ShipmentInfo：买家无 modifications；商家 / 运营含修改记录 {modified_at, before, after}")
    void shipmentInfoByView() {
        String[] base = {"express_company", "express_company_name", "tracking_no", "shipped_at", "updated_at"};
        assertFields(shipment(OrderView.BUYER), base);

        JsonNode merchant = shipment(OrderView.MERCHANT_FULL);
        assertFields(merchant, with(base, "modifications"));
        JsonNode modification = merchant.get("modifications").get(0);
        assertFields(modification, "modified_at", "before", "after");
        assertFields(modification.get("before"), "express_company", "express_company_name", "tracking_no");
        assertThat(modification.get("before").get("tracking_no").asString()).isEqualTo("SF1234567890");
        assertThat(merchant.get("express_company_name").asString()).isEqualTo("安能物流");
    }

    @Test
    @DisplayName("REQ-032-AC1 LogisticsTrace：轨迹按时间倒序，最新节点在最上方")
    void logisticsTraceSorted() {
        LogisticsTrace trace = LogisticsTrace.of(
                SF,
                SHIPPED_AT,
                List.of(
                        new LogisticsTrace.Item(TraceNode.COLLECTED, "已揽收", SHIPPED_AT.plusHours(2)),
                        new LogisticsTrace.Item(TraceNode.DELIVERING, "派送中", SHIPPED_AT.plusDays(2)),
                        new LogisticsTrace.Item(TraceNode.IN_TRANSIT, "运输中", SHIPPED_AT.plusDays(1))));
        JsonNode node = mapper.valueToTree(trace);

        assertFields(
                node,
                "express_company",
                "express_company_name",
                "tracking_no",
                "shipped_at",
                "trace_state",
                "traces",
                "latest_node",
                "latest_node_at");
        assertFields(node.get("traces").get(0), "node", "description", "occurred_at");
        assertThat(trace.traces())
                .extracting(LogisticsTrace.Item::node)
                .containsExactly(TraceNode.DELIVERING, TraceNode.IN_TRANSIT, TraceNode.COLLECTED);
        assertThat(node.get("trace_state").asString()).isEqualTo("HAS_NODES");
        assertThat(node.get("latest_node").asString()).isEqualTo("DELIVERING");
    }

    @Test
    @DisplayName("刚发货无轨迹：NO_NODES（「商家已发货，等待揽收」），最新节点为 null")
    void logisticsTraceEmpty() {
        JsonNode node = mapper.valueToTree(LogisticsTrace.of(SF, SHIPPED_AT, List.of()));

        assertThat(node.get("trace_state").asString()).isEqualTo("NO_NODES");
        assertThat(node.get("traces")).isEmpty();
        assertThat(node.get("latest_node").isNull()).isTrue();
        assertThat(node.get("latest_node_at").isNull()).isTrue();
    }

    @Test
    @DisplayName("MerchantOrderListItem = OrderSummary 全部字段 + 商家列表字段")
    void merchantOrderListItem() {
        JsonNode node = mapper.valueToTree(new MerchantOrderListItem(
                TradeSamples.summary(),
                new BuyerBrief("林小砚", "138****0001"),
                "广东省 肇庆市 端州区",
                new ActiveAftersaleBrief(
                        "SH2026112509300001", AftersaleType.REFUND_ONLY, AftersaleStatus.PENDING_MERCHANT),
                null,
                false,
                ShipDisabledReason.HAS_PENDING_REFUND));

        assertFields(
                node,
                with(
                        TradeSamples.HEADER_FIELDS,
                        "items",
                        "buyer",
                        "receiver_region",
                        "active_aftersale",
                        "shipment_brief",
                        "can_ship",
                        "ship_disabled_reason"));
        assertFields(node.get("active_aftersale"), "aftersale_no", "aftersale_type", "status");
        assertThat(node.get("ship_disabled_reason").asString()).isEqualTo("HAS_PENDING_REFUND");
        assertThat(node.get("shipment_brief").isNull()).isTrue();
    }

    private static String[] with(String[] base, String... more) {
        List<String> all = new ArrayList<>(Arrays.asList(base));
        all.addAll(Arrays.asList(more));
        return all.toArray(String[]::new);
    }
}
