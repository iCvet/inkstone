package com.inkstone.shop.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** ShopBrief（api.md 1.4）：{@code {shop_id, shop_name, logo_url?}}。 */
@JsonTest
class ShopBriefJsonTest {

    @Autowired
    private JsonMapper mapper;

    @Test
    @DisplayName("多数场景只返回 shop_id、shop_name")
    void withoutLogo() {
        JsonNode node = mapper.valueToTree(ShopBrief.of(1L, "墨石斋"));

        assertFields(node, "shop_id", "shop_name");
        assertThat(node.get("shop_name").asString()).isEqualTo("墨石斋");
    }

    @Test
    @DisplayName("按需返回 logo_url；未设置 Logo 时为 null")
    void withLogo() {
        JsonNode set = mapper.valueToTree(ShopBrief.withLogo(1L, "墨石斋", "/files/pub/logo.png"));
        JsonNode unset = mapper.valueToTree(ShopBrief.withLogo(2L, "青石居", null));

        assertFields(set, "shop_id", "shop_name", "logo_url");
        assertThat(set.get("logo_url").asString()).isEqualTo("/files/pub/logo.png");
        assertFields(unset, "shop_id", "shop_name", "logo_url");
        assertThat(unset.get("logo_url").isNull()).isTrue();
    }
}
