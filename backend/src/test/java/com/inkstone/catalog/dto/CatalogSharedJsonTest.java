package com.inkstone.catalog.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.product.domain.ProductCategory;
import com.inkstone.product.domain.ProductDisplayStatus;
import com.inkstone.product.domain.ProductType;
import com.inkstone.shop.dto.ShopBrief;
import com.inkstone.system.dto.FileBrief;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 商品卡片与来源跳转目标（api/catalog.md 3.4、3.5）。 */
@JsonTest
class CatalogSharedJsonTest {

    @Autowired
    private JsonMapper mapper;

    @Test
    @DisplayName("ProductCard 字段与 catalog.md 3.4 一致")
    void productCard() {
        JsonNode node = mapper.valueToTree(new ProductCard(
                1001L,
                "端溪麻子坑 蝠寿双全随形砚",
                ProductType.UNIQUE,
                ProductCategory.INKSTONE,
                new FileBrief(71L, "/files/pub/g1.jpg", "/files/pub/g1_800.jpg", "/files/pub/g1_400.jpg"),
                new BigDecimal("6800.00"),
                false,
                ProductDisplayStatus.ON_SALE,
                ShopBrief.of(1L, "墨石斋"),
                OffsetDateTime.parse("2026-11-20T17:10:00+08:00")));

        assertFields(
                node,
                "product_id",
                "name",
                "product_type",
                "category",
                "main_image",
                "price",
                "is_price_from",
                "display_status",
                "display_label",
                "is_purchasable",
                "shop",
                "listed_at");
        assertFields(node.get("main_image"), "file_id", "url", "thumb_url", "thumb_small_url");
        assertFields(node.get("shop"), "shop_id", "shop_name");
        assertThat(node.get("display_label").asString()).isEqualTo("在售");
        assertThat(node.get("is_purchasable").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("SourceTarget：商品文化档案落点 PG-004 锚点 culture-story")
    void archiveSource() {
        JsonNode node = mapper.valueToTree(SourceTarget.archive("端溪麻子坑 蝠寿双全随形砚", 1001L, 3001L));

        assertFields(node, "source_type", "display_title", "target", "source_version_id");
        assertFields(node.get("target"), "kind", "product_id", "anchor", "knowledge_entry_id");
        assertThat(node.get("display_title").asString()).isEqualTo("[商品文化档案] 端溪麻子坑 蝠寿双全随形砚");
        assertThat(node.get("target").get("kind").asString()).isEqualTo("PRODUCT_CULTURE_STORY");
        assertThat(node.get("target").get("anchor").asString()).isEqualTo("culture-story");
        assertThat(node.get("target").get("knowledge_entry_id").isNull()).isTrue();
    }

    @Test
    @DisplayName("SourceTarget：平台知识库落点 PG-045")
    void entrySource() {
        JsonNode node = mapper.valueToTree(SourceTarget.entry("石品花纹", "鱼脑冻", 61L, 9061L));

        assertThat(node.get("source_type").asString()).isEqualTo("ENTRY");
        assertThat(node.get("display_title").asString()).isEqualTo("[平台知识库] 石品花纹 · 鱼脑冻");
        assertThat(node.get("target").get("kind").asString()).isEqualTo("KNOWLEDGE_ENTRY");
        assertThat(node.get("target").get("knowledge_entry_id").asLong()).isEqualTo(61);
        assertThat(node.get("target").get("product_id").isNull()).isTrue();
        assertThat(node.get("source_version_id").asLong()).isEqualTo(9061);
    }
}
