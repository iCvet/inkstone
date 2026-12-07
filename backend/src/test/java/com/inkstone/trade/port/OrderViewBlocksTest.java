package com.inkstone.trade.port;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 订单读端口的区块收集器（api/trade.md 1.2.3）。 */
class OrderViewBlocksTest {

    record Payment(String payNo) implements OrderViewBlock.Payment {}

    record ReturnBack(String returnNo) implements OrderViewBlock.ReturnBack {}

    record Shipment(String trackingNo) implements OrderViewBlock.Shipment {}

    record Aftersale(String aftersaleNo) implements OrderViewBlock.Aftersale {}

    record ActiveAftersale(String aftersaleNo) implements OrderViewBlock.ActiveAftersale {}

    record Settlement(String recordNo) implements OrderViewBlock.Settlement {}

    @Test
    @DisplayName("按订单收集各模块区块；列表区块按写入顺序；没有数据的订单为空")
    void collectsByOrder() {
        OrderViewBlocks blocks = new OrderViewBlocks();
        blocks.putPayment(1L, new Payment("ZF1"));
        blocks.addReturnBack(1L, new ReturnBack("TH1"));
        blocks.addReturnBack(1L, new ReturnBack("TH2"));
        blocks.putShipment(1L, new Shipment("SF1"));
        blocks.addAftersale(1L, new Aftersale("SH2"));
        blocks.addAftersale(1L, new Aftersale("SH1"));
        blocks.putActiveAftersale(1L, new ActiveAftersale("SH2"));
        blocks.putSettlement(1L, new Settlement("JS1"));

        assertThat(blocks.payment(1L)).contains(new Payment("ZF1"));
        assertThat(blocks.returnBacks(1L)).containsExactly(new ReturnBack("TH1"), new ReturnBack("TH2"));
        assertThat(blocks.shipment(1L)).contains(new Shipment("SF1"));
        assertThat(blocks.aftersales(1L)).containsExactly(new Aftersale("SH2"), new Aftersale("SH1"));
        assertThat(blocks.activeAftersale(1L)).contains(new ActiveAftersale("SH2"));
        assertThat(blocks.settlement(1L)).contains(new Settlement("JS1"));

        assertThat(blocks.payment(2L)).isEmpty();
        assertThat(blocks.returnBacks(2L)).isEmpty();
        assertThat(blocks.shipment(2L)).isEmpty();
        assertThat(blocks.aftersales(2L)).isEmpty();
        assertThat(blocks.activeAftersale(2L)).isEmpty();
        assertThat(blocks.settlement(2L)).isEmpty();
    }

    @Test
    @DisplayName("同一订单的单值区块重复提供时报错（实现方的缺陷，不静默覆盖）")
    void rejectsDuplicateSingleBlock() {
        OrderViewBlocks blocks = new OrderViewBlocks();
        blocks.putPayment(1L, new Payment("ZF1"));

        assertThatThrownBy(() -> blocks.putPayment(1L, new Payment("ZF2")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("订单 1");
    }

    @Test
    @DisplayName("视图分组：商家完整 / 脱敏都是商家；后台 = 商家 + 运营；商家脱敏、运营、导购的收货信息脱敏")
    void viewGroups() {
        assertThat(OrderView.MERCHANT_FULL.isMerchant()).isTrue();
        assertThat(OrderView.MERCHANT_MASKED.isMerchant()).isTrue();
        assertThat(OrderView.OPS.isMerchant()).isFalse();
        assertThat(OrderView.OPS.isBackOffice()).isTrue();
        assertThat(OrderView.BUYER.isBackOffice()).isFalse();
        assertThat(OrderView.GUIDE.isBackOffice()).isFalse();
        assertThat(OrderView.values())
                .filteredOn(OrderView::isReceiverMasked)
                .containsExactlyInAnyOrder(OrderView.MERCHANT_MASKED, OrderView.OPS, OrderView.GUIDE);
    }
}
