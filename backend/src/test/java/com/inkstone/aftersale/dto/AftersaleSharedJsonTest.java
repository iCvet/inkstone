package com.inkstone.aftersale.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.aftersale.domain.AftersaleDeadlineType;
import com.inkstone.aftersale.domain.AftersaleEntryState;
import com.inkstone.aftersale.domain.AftersaleReason;
import com.inkstone.aftersale.domain.AftersaleStatus;
import com.inkstone.aftersale.domain.AftersaleType;
import com.inkstone.product.domain.ProductType;
import com.inkstone.shop.dto.ShopBrief;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 售后共享结构（api/aftersale.md 4.1、4.3）：结构先行，S2 填充。 */
@JsonTest
class AftersaleSharedJsonTest {

    @Autowired
    private JsonMapper mapper;

    @Test
    @DisplayName("AftersaleSummary 字段与 aftersale.md 4.1 一致")
    void aftersaleSummary() {
        OffsetDateTime appliedAt = OffsetDateTime.parse("2026-11-25T09:30:00+08:00");
        JsonNode node = mapper.valueToTree(new AftersaleSummary(
                "SH2026112509300001",
                "2026112114351201",
                9001L,
                ShopBrief.of(1L, "墨石斋"),
                new AftersaleSummary.Product(1001L, ProductType.UNIQUE, "端溪麻子坑 蝠寿双全随形砚", "/files/pub/g1.jpg", null),
                AftersaleType.REFUND_ONLY,
                AftersaleReason.DAMAGED,
                false,
                null,
                new BigDecimal("6800"),
                AftersaleStatus.PENDING_MERCHANT,
                AftersaleDeadlineType.HANDLE,
                appliedAt.plusHours(48),
                appliedAt,
                null,
                1));

        assertFields(
                node,
                "aftersale_no",
                "order_no",
                "order_item_id",
                "shop",
                "product",
                "aftersale_type",
                "reason",
                "is_before_shipment",
                "refund_qty",
                "refund_amount",
                "status",
                "current_deadline_type",
                "current_deadline",
                "applied_at",
                "finished_at",
                "apply_seq");
        assertFields(node.get("product"), "product_id", "product_type", "product_name", "main_image_url", "spec_text");
        assertThat(node.get("refund_amount").asString()).isEqualTo("6800.00");
        assertThat(node.get("current_deadline_type").asString()).isEqualTo("HANDLE");
    }

    @Test
    @DisplayName("AftersaleEntry 字段与 aftersale.md 4.3 一致")
    void aftersaleEntry() {
        JsonNode node = mapper.valueToTree(new AftersaleEntry(AftersaleEntryState.APPLY, null, 0, 3));

        assertFields(node, "state", "active_aftersale_no", "apply_count", "apply_limit");
        assertThat(node.get("state").asString()).isEqualTo("APPLY");
    }
}
