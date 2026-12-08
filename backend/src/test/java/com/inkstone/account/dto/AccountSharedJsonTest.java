package com.inkstone.account.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** account 共享结构序列化（api/account.md 4.1、4.2）。 */
@JsonTest
class AccountSharedJsonTest {

    @Autowired
    private JsonMapper mapper;

    @Test
    @DisplayName("Address 字段与 account.md 4.1 一致")
    void address() {
        JsonNode node = mapper.valueToTree(new Address(
                11L,
                "林小砚",
                "13800000001",
                "440000",
                "广东省",
                "441200",
                "肇庆市",
                "441202",
                "端州区",
                "端州三路 88 号 2 栋 301",
                true,
                OffsetDateTime.parse("2026-11-20T10:00:00+08:00")));

        assertFields(
                node,
                "address_id",
                "receiver_name",
                "receiver_phone",
                "province_code",
                "province_name",
                "city_code",
                "city_name",
                "district_code",
                "district_name",
                "detail",
                "is_default",
                "updated_at");
        assertThat(node.get("is_default").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("Address.toString 只输出脱敏手机号与省市区，不含收货人、完整手机号与详细地址")
    void addressToStringMasked() {
        Address address = new Address(
                11L,
                "林小砚",
                "13800000001",
                "440000",
                "广东省",
                "441200",
                "肇庆市",
                "441202",
                "端州区",
                "端州三路 88 号 2 栋 301",
                true,
                OffsetDateTime.parse("2026-11-20T10:00:00+08:00"));
        Address oddPhone =
                new Address(12L, null, "0758-1234567", null, null, null, null, null, null, null, false, null);

        assertThat(address.toString())
                .contains("138****0001", "广东省 肇庆市 端州区")
                .doesNotContain("13800000001", "林小砚", "端州三路");
        assertThat(oddPhone.toString()).contains("receiverPhoneMasked=****").doesNotContain("1234567");
    }

    @Test
    @DisplayName("Region 字段与 account.md 4.2 一致")
    void region() {
        JsonNode node = mapper.valueToTree(new Region("441202", "端州区", 3, false));

        assertFields(node, "code", "name", "region_level", "has_children");
        assertThat(node.get("region_level").asInt()).isEqualTo(3);
    }
}
