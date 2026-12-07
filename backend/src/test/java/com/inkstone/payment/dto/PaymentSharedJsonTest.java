package com.inkstone.payment.dto;

import static com.inkstone.support.JsonShape.assertFields;
import static org.assertj.core.api.Assertions.assertThat;

import com.inkstone.payment.domain.PayChannel;
import com.inkstone.payment.domain.RefundInitiatorType;
import com.inkstone.payment.domain.RefundStatus;
import com.inkstone.payment.domain.ReturnBackReason;
import com.inkstone.payment.domain.ReturnBackStatus;
import com.inkstone.trade.port.OrderView;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 支付类共享结构按视图取舍字段（api/payment.md 4.1～4.3、trade.md 1.2.2）。 */
@JsonTest
class PaymentSharedJsonTest {

    private static final OffsetDateTime T = OffsetDateTime.parse("2026-11-21T14:35:40+08:00");

    @Autowired
    private JsonMapper mapper;

    private JsonNode payment(OrderView view) {
        return mapper.valueToTree(
                PaymentBrief.of(view, PayChannel.MOCK, T, "ZF2026112114353901", "MOCK2026112114354001"));
    }

    @Test
    @DisplayName("PaymentBrief：买家 / 导购 channel、paid_at；商家另含 pay_no；运营另含 channel_trade_no")
    void paymentBriefByView() {
        assertFields(payment(OrderView.BUYER), "channel", "paid_at");
        assertFields(payment(OrderView.GUIDE), "channel", "paid_at");
        assertFields(payment(OrderView.MERCHANT_MASKED), "channel", "paid_at", "pay_no");
        assertFields(payment(OrderView.MERCHANT_FULL), "channel", "paid_at", "pay_no");
        JsonNode ops = payment(OrderView.OPS);
        assertFields(ops, "channel", "paid_at", "pay_no", "channel_trade_no");
        assertThat(ops.get("channel_trade_no").asString()).isEqualTo("MOCK2026112114354001");
    }

    private JsonNode returnBack(OrderView view, ReturnBackStatus status) {
        return mapper.valueToTree(ReturnBackBrief.of(
                view,
                ReturnBackReason.DUPLICATE_PAYMENT,
                new BigDecimal("6800"),
                status,
                PayChannel.MOCK,
                null,
                "TH2026112114400001",
                "ZF2026112114353902"));
    }

    @Test
    @DisplayName("ReturnBackBrief：买家端「退回失败」仍为 RETURNING，不返回单号")
    void returnBackBuyer() {
        JsonNode node = returnBack(OrderView.BUYER, ReturnBackStatus.FAILED);

        assertFields(node, "reason", "amount", "buyer_status", "channel", "returned_at");
        assertThat(node.get("buyer_status").asString()).isEqualTo("RETURNING");
        assertThat(node.get("amount").asString()).isEqualTo("6800.00");
    }

    @Test
    @DisplayName("ReturnBackBrief：运营另含 return_no、status（实际状态）、pay_no")
    void returnBackOps() {
        JsonNode node = returnBack(OrderView.OPS, ReturnBackStatus.FAILED);

        assertFields(
                node, "reason", "amount", "buyer_status", "channel", "returned_at", "return_no", "status", "pay_no");
        assertThat(node.get("status").asString()).isEqualTo("FAILED");
        assertThat(returnBack(OrderView.MERCHANT_FULL, ReturnBackStatus.RETURNED)
                        .has("return_no"))
                .isFalse();
    }

    private JsonNode refund(OrderView view, String failureReason) {
        return mapper.valueToTree(RefundRecord.of(
                view,
                new BigDecimal("6800"),
                PayChannel.MOCK,
                RefundStatus.FAILED,
                T,
                T.plusSeconds(5),
                "TK2026112910053301",
                RefundInitiatorType.SYSTEM,
                failureReason));
    }

    @Test
    @DisplayName("RefundRecord：买家 6 个字段；商家另含 initiator_type；运营另含 failure_reason（可为 null）")
    void refundRecordByView() {
        String[] common = {"amount", "channel", "status", "requested_at", "completed_at", "channel_refund_no"};
        assertFields(refund(OrderView.BUYER, "渠道超时"), common);
        assertFields(
                refund(OrderView.MERCHANT_MASKED, "渠道超时"),
                "amount",
                "channel",
                "status",
                "requested_at",
                "completed_at",
                "channel_refund_no",
                "initiator_type");
        JsonNode ops = refund(OrderView.OPS, null);
        assertFields(
                ops,
                "amount",
                "channel",
                "status",
                "requested_at",
                "completed_at",
                "channel_refund_no",
                "initiator_type",
                "failure_reason");
        assertThat(ops.get("failure_reason").isNull()).isTrue();
        assertThat(refund(OrderView.OPS, "渠道超时").get("failure_reason").asString())
                .isEqualTo("渠道超时");
    }
}
