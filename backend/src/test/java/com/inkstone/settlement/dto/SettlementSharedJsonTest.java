package com.inkstone.settlement.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inkstone.settlement.domain.SettlementSelectDisabledReason;
import com.inkstone.settlement.domain.SettlementStatus;
import com.inkstone.settlement.domain.SettlementStatusNote;
import com.inkstone.shop.domain.ShopStatus;
import com.inkstone.shop.dto.ShopBrief;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 结算共享结构（api/settlement.md 4.1～4.3）。 */
@JsonTest
class SettlementSharedJsonTest {

    @Autowired
    private JsonMapper mapper;

    @Test
    @DisplayName("SettlementBrief 字段与 settlement.md 4.1 一致")
    void settlementBrief() {
        JsonNode node = mapper.valueToTree(
                new SettlementBrief("JS2026120114380501", SettlementStatus.PENDING, new BigDecimal("6460")));

        assertFields(node, "record_no", "status", "merchant_amount");
        assertThat(node.get("merchant_amount").asString()).isEqualTo("6460.00");
    }

    @Test
    @DisplayName("SettlementRecordItem 字段与 settlement.md 4.2 一致；shop = ShopBrief + shop_status")
    void settlementRecordItem() {
        OffsetDateTime completedAt = OffsetDateTime.parse("2026-12-01T14:38:05+08:00");
        JsonNode node = mapper.valueToTree(new SettlementRecordItem(
                "JS2026120114380501",
                completedAt,
                "2026112114351201",
                new SettlementRecordItem.Shop(ShopBrief.of(1L, "墨石斋"), ShopStatus.OPEN),
                "端溪麻子坑 蝠寿双全随形砚",
                new BigDecimal("6800"),
                BigDecimal.ZERO,
                new BigDecimal("6800"),
                new BigDecimal("5"),
                new BigDecimal("340"),
                new BigDecimal("6460"),
                SettlementStatus.PENDING,
                SettlementStatusNote.FREEZING,
                completedAt.plusDays(7),
                null,
                null,
                false,
                SettlementSelectDisabledReason.NOT_SETTLEABLE));

        assertFields(
                node,
                "record_no",
                "generated_at",
                "order_no",
                "shop",
                "product_summary",
                "paid_amount",
                "refunded_amount",
                "settle_base_amount",
                "commission_rate",
                "commission_amount",
                "merchant_amount",
                "status",
                "status_note",
                "settleable_at",
                "settled_at",
                "batch_no",
                "can_select",
                "select_disabled_reason");
        assertFields(node.get("shop"), "shop_id", "shop_name", "shop_status");
        assertThat(node.get("commission_rate").asString()).isEqualTo("5.00");
        assertThat(node.get("status_note").asString()).isEqualTo("FREEZING");
    }

    @Test
    @DisplayName("SettlementSummary：ledger、by_status（4 个状态编码为键）、settled_commission_total")
    void settlementSummary() {
        Map<SettlementStatus, SettlementSummary.StatusTotal> byStatus = new EnumMap<>(SettlementStatus.class);
        for (SettlementStatus status : SettlementStatus.values()) {
            byStatus.put(status, new SettlementSummary.StatusTotal(1, new BigDecimal("6460")));
        }
        JsonNode node = mapper.valueToTree(new SettlementSummary(
                new SettlementSummary.Ledger(
                        4,
                        new BigDecimal("27200"),
                        BigDecimal.ZERO,
                        new BigDecimal("27200"),
                        new BigDecimal("1360"),
                        new BigDecimal("25840")),
                byStatus,
                new BigDecimal("340")));

        assertFields(node, "ledger", "by_status", "settled_commission_total");
        assertFields(
                node.get("ledger"),
                "count",
                "paid_total",
                "refunded_total",
                "settle_base_total",
                "commission_total",
                "merchant_total");
        assertFields(node.get("by_status"), "PENDING", "SETTLEABLE", "SETTLED", "CANCELLED");
        assertFields(node.get("by_status").get("PENDING"), "count", "merchant_total");
        assertThat(node.get("settled_commission_total").asString()).isEqualTo("340.00");
    }

    @Test
    @DisplayName("by_status 必须包含全部 4 个状态")
    void byStatusComplete() {
        Map<SettlementStatus, SettlementSummary.StatusTotal> partial =
                Map.of(SettlementStatus.PENDING, new SettlementSummary.StatusTotal(1, BigDecimal.ONE));

        assertThatThrownBy(() -> new SettlementSummary(null, partial, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
