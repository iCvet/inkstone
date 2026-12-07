package com.inkstone.trade.port;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** {@link OrderViewContributor} 的区块收集器：单值区块按订单唯一，列表区块按写入顺序追加。非线程安全，每次组装新建。 */
public final class OrderViewBlocks {

    private final Map<Long, OrderViewBlock.Payment> payments = new HashMap<>();
    private final Map<Long, List<OrderViewBlock.ReturnBack>> returnBacks = new HashMap<>();
    private final Map<Long, OrderViewBlock.Shipment> shipments = new HashMap<>();
    private final Map<Long, List<OrderViewBlock.Aftersale>> aftersales = new HashMap<>();
    private final Map<Long, OrderViewBlock.ActiveAftersale> activeAftersales = new HashMap<>();
    private final Map<Long, OrderViewBlock.Settlement> settlements = new HashMap<>();

    public void putPayment(Long orderId, OrderViewBlock.Payment block) {
        putOnce(payments, orderId, block);
    }

    public void addReturnBack(Long orderId, OrderViewBlock.ReturnBack block) {
        returnBacks.computeIfAbsent(orderId, k -> new ArrayList<>()).add(block);
    }

    public void putShipment(Long orderId, OrderViewBlock.Shipment block) {
        putOnce(shipments, orderId, block);
    }

    public void addAftersale(Long orderId, OrderViewBlock.Aftersale block) {
        aftersales.computeIfAbsent(orderId, k -> new ArrayList<>()).add(block);
    }

    public void putActiveAftersale(Long orderId, OrderViewBlock.ActiveAftersale block) {
        putOnce(activeAftersales, orderId, block);
    }

    public void putSettlement(Long orderId, OrderViewBlock.Settlement block) {
        putOnce(settlements, orderId, block);
    }

    public Optional<OrderViewBlock.Payment> payment(Long orderId) {
        return Optional.ofNullable(payments.get(orderId));
    }

    public List<OrderViewBlock.ReturnBack> returnBacks(Long orderId) {
        return List.copyOf(returnBacks.getOrDefault(orderId, List.of()));
    }

    public Optional<OrderViewBlock.Shipment> shipment(Long orderId) {
        return Optional.ofNullable(shipments.get(orderId));
    }

    public List<OrderViewBlock.Aftersale> aftersales(Long orderId) {
        return List.copyOf(aftersales.getOrDefault(orderId, List.of()));
    }

    public Optional<OrderViewBlock.ActiveAftersale> activeAftersale(Long orderId) {
        return Optional.ofNullable(activeAftersales.get(orderId));
    }

    public Optional<OrderViewBlock.Settlement> settlement(Long orderId) {
        return Optional.ofNullable(settlements.get(orderId));
    }

    private static <B> void putOnce(Map<Long, B> blocks, Long orderId, B block) {
        if (blocks.putIfAbsent(orderId, block) != null) {
            throw new IllegalStateException(
                    "订单 " + orderId + " 的区块重复提供：" + block.getClass().getSimpleName());
        }
    }
}
