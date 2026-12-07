package com.inkstone.trade.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.common.audit.OperationAction;
import com.inkstone.common.audit.OperatorType;
import com.inkstone.system.dto.OperationRecord;
import com.inkstone.trade.domain.ConfirmReceiptDisabledReason;
import com.inkstone.trade.port.OrderViewBlock;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 订单类共享结构（api/trade.md 4.1～4.5）。 */
@JsonTest
class TradeSharedJsonTest {

    @Autowired
    private JsonMapper mapper;

    /** 上层模块区块的替身：验证按运行时类型序列化。 */
    record SamplePayment(String channel, OffsetDateTime paidAt) implements OrderViewBlock.Payment {}

    record SampleSettlement(String recordNo) implements OrderViewBlock.Settlement {}

    private static final ReceiverInfo RECEIVER =
            ReceiverInfo.full("林小砚", "13800000001", "138****0001", "广东省", "肇庆市", "端州区", "端州三路 88 号 2 栋 301");

    private static final OrderAmounts AMOUNTS = new OrderAmounts(
            new BigDecimal("6800"), BigDecimal.ZERO, new BigDecimal("6800"), new BigDecimal("6800"), BigDecimal.ZERO);

    @Test
    @DisplayName("OrderItemSnapshot 字段与 trade.md 4.1 一致；孤品确认记录 {text, confirmed_at}")
    void orderItemSnapshot() {
        JsonNode node = mapper.valueToTree(TradeSamples.uniqueItem());

        assertFields(
                node,
                "order_item_id",
                "product_id",
                "sku_id",
                "product_type",
                "product_name",
                "main_image_url",
                "spec_text",
                "unit_price",
                "quantity",
                "item_amount",
                "seven_day_return",
                "unique_confirmation",
                "refunded_amount",
                "refunded_qty");
        assertFields(node.get("unique_confirmation"), "text", "confirmed_at");
        assertThat(node.get("unique_confirmation").get("text").asString()).isEqualTo("我已知晓并确认：该商品不支持七天无理由退货");
        assertThat(node.get("seven_day_return").asString()).isEqualTo("NOT_SUPPORTED");
        assertThat(node.get("refunded_amount").asString()).isEqualTo("0.00");
    }

    @Test
    @DisplayName("OrderSummary 字段与 trade.md 4.2 一致；items 为快照子集")
    void orderSummary() {
        JsonNode node = mapper.valueToTree(TradeSamples.summary());

        assertFields(node, with(TradeSamples.HEADER_FIELDS, "items"));
        assertFields(node.get("shop"), "shop_id", "shop_name");
        assertFields(
                node.get("items").get(0),
                "order_item_id",
                "product_id",
                "product_type",
                "product_name",
                "main_image_url",
                "spec_text",
                "quantity",
                "unit_price");
        assertThat(node.get("payable_amount").asString()).isEqualTo("6800.00");
    }

    @Test
    @DisplayName("ReceiverInfo：完整形态与脱敏形态（不返回完整手机号与详细地址）")
    void receiverInfo() {
        JsonNode full = mapper.valueToTree(RECEIVER);
        JsonNode masked = mapper.valueToTree(RECEIVER.masked());

        String[] fields = {
            "receiver_name",
            "receiver_phone",
            "receiver_phone_masked",
            "province_name",
            "city_name",
            "district_name",
            "detail",
            "is_masked"
        };
        assertFields(full, fields);
        assertFields(masked, fields);
        assertThat(full.get("is_masked").asBoolean()).isFalse();
        assertThat(masked.get("is_masked").asBoolean()).isTrue();
        assertThat(masked.get("receiver_phone").isNull()).isTrue();
        assertThat(masked.get("detail").isNull()).isTrue();
        assertThat(masked.get("receiver_phone_masked").asString()).isEqualTo("138****0001");
    }

    @Test
    @DisplayName("OrderDetail 买家视图：不含 buyer、settlement、operation_records；上层区块按运行时类型输出")
    void orderDetailBuyer() {
        OffsetDateTime paidAt = TradeSamples.CREATED_AT.plusSeconds(28);
        JsonNode node = mapper.valueToTree(new OrderDetail(
                TradeSamples.header(),
                List.of(TradeSamples.uniqueItem()),
                RECEIVER,
                null,
                null,
                AMOUNTS,
                new SamplePayment("MOCK", paidAt),
                List.of(),
                null,
                List.of(),
                null,
                null));

        assertFields(
                node,
                with(
                        TradeSamples.HEADER_FIELDS,
                        "items",
                        "receiver",
                        "buyer_remark",
                        "amounts",
                        "payment",
                        "return_backs",
                        "shipment",
                        "aftersales"));
        assertFields(node.get("payment"), "channel", "paid_at");
        assertFields(
                node.get("amounts"),
                "goods_amount",
                "freight_amount",
                "payable_amount",
                "paid_amount",
                "refunded_amount");
        assertThat(node.get("amounts").get("freight_amount").asString()).isEqualTo("0.00");
        assertThat(node.get("shipment").isNull()).isTrue();
        assertThat(node.get("items").get(0).has("sku_id")).isTrue();
    }

    @Test
    @DisplayName("OrderDetail 商家 / 运营视图：含 buyer、settlement（可为 null）、operation_records")
    void orderDetailBackOffice() {
        OperationRecord record = new OperationRecord(
                TradeSamples.CREATED_AT, OperatorType.BUYER, "林小砚", OperationAction.ORDER_CREATE, null);
        JsonNode pending = mapper.valueToTree(backOffice(Optional.empty(), record));
        JsonNode settled = mapper.valueToTree(backOffice(Optional.of(new SampleSettlement("JS1")), record));

        assertFields(
                pending,
                with(
                        TradeSamples.HEADER_FIELDS,
                        "items",
                        "receiver",
                        "buyer",
                        "buyer_remark",
                        "amounts",
                        "payment",
                        "return_backs",
                        "shipment",
                        "aftersales",
                        "settlement",
                        "operation_records"));
        assertFields(pending.get("buyer"), "nickname", "phone_masked");
        assertThat(pending.get("settlement").isNull()).isTrue();
        assertThat(pending.get("payment").isNull()).isTrue();
        assertThat(settled.get("settlement").get("record_no").asString()).isEqualTo("JS1");
        assertThat(settled.get("operation_records").get(0).get("action_label").asString())
                .isEqualTo("提交订单");
    }

    @Test
    @DisplayName("BuyerOrderActions 字段与 trade.md 4.5 一致")
    void buyerOrderActions() {
        JsonNode node = mapper.valueToTree(new BuyerOrderActions(
                false, false, false, false, ConfirmReceiptDisabledReason.HAS_ACTIVE_AFTERSALE, false));

        assertFields(
                node,
                "can_pay",
                "can_cancel",
                "is_pay_confirming",
                "can_confirm_receipt",
                "confirm_receipt_disabled_reason",
                "can_merge_pay");
        assertThat(node.get("confirm_receipt_disabled_reason").asString()).isEqualTo("HAS_ACTIVE_AFTERSALE");
    }

    private static OrderDetail backOffice(Optional<OrderViewBlock.Settlement> settlement, OperationRecord record) {
        return new OrderDetail(
                TradeSamples.header(),
                List.of(TradeSamples.uniqueItem()),
                RECEIVER.masked(),
                new BuyerBrief("林小砚", "138****0001"),
                "请用木盒包装",
                AMOUNTS,
                null,
                List.of(),
                null,
                List.of(),
                settlement,
                List.of(record));
    }

    private static String[] with(String[] base, String... more) {
        List<String> all = new ArrayList<>(Arrays.asList(base));
        all.addAll(Arrays.asList(more));
        return all.toArray(String[]::new);
    }
}
