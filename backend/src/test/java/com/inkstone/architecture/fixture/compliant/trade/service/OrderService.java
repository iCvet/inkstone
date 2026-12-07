package com.inkstone.architecture.fixture.compliant.trade.service;

import com.inkstone.architecture.fixture.compliant.cart.service.CartService;
import com.inkstone.architecture.fixture.compliant.trade.domain.Order;
import com.inkstone.architecture.fixture.compliant.trade.dto.PaymentView;
import com.inkstone.architecture.fixture.compliant.trade.mapper.OrderMapper;
import org.springframework.stereotype.Service;

/** 合规：service 使用本模块 mapper / domain，调用下层模块 service；@ViewShaped 结构经工厂构造。 */
@Service
public class OrderService {
    OrderMapper orderMapper;
    Order order;
    CartService cartService;

    PaymentView paymentView(boolean backOffice) {
        return PaymentView.of(backOffice, "MOCK", "ZF1", null);
    }
}
