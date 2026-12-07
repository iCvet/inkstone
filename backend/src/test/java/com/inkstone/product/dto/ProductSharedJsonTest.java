package com.inkstone.product.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.product.domain.ProductDisplayStatus;
import com.inkstone.product.domain.ProductStatus;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 商品实时状态与 SKU 实时状态（api/catalog.md 3.1、3.2）。 */
@JsonTest
class ProductSharedJsonTest {

    @Autowired
    private JsonMapper mapper;

    @Test
    @DisplayName("买家端不返回 product_status（避免暴露违规下架）")
    void buyerLiveState() {
        JsonNode node = mapper.valueToTree(ProductLiveState.forBuyer(1001L, ProductDisplayStatus.LOCKED));

        assertFields(node, "product_id", "display_status", "display_label", "is_listed", "is_purchasable");
        assertThat(node.get("display_status").asString()).isEqualTo("LOCKED");
        assertThat(node.get("display_label").asString()).isEqualTo("已被拍下");
        assertThat(node.get("is_listed").asBoolean()).isTrue();
        assertThat(node.get("is_purchasable").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("商家端 / 内部含落库状态")
    void merchantLiveState() {
        JsonNode node = mapper.valueToTree(
                ProductLiveState.forBackOffice(1001L, ProductStatus.VIOLATION_OFF, ProductDisplayStatus.OFF_SHELF));

        assertFields(
                node, "product_id", "product_status", "display_status", "display_label", "is_listed", "is_purchasable");
        assertThat(node.get("product_status").asString()).isEqualTo("VIOLATION_OFF");
        assertThat(node.get("display_label").asString()).isEqualTo("已下架");
    }

    @Test
    @DisplayName("SkuLiveState 字段与 catalog.md 3.2 一致，价格为 2 位小数字符串")
    void skuLiveState() {
        JsonNode node = mapper.valueToTree(
                new SkuLiveState(5001L, List.of(), "", new BigDecimal("6800"), 1, false, "仅剩 1 件", 1, null));

        assertFields(
                node,
                "sku_id",
                "spec_value_ids",
                "spec_text",
                "price",
                "stock",
                "is_sold_out",
                "stock_hint",
                "max_buy_qty",
                "image");
        assertThat(node.get("price").asString()).isEqualTo("6800.00");
        assertThat(node.get("spec_value_ids").isArray()).isTrue();
    }
}
