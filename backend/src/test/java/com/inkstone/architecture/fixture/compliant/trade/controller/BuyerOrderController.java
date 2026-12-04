package com.inkstone.architecture.fixture.compliant.trade.controller;

import com.inkstone.architecture.fixture.compliant.trade.dto.OrderDetailResponse;
import com.inkstone.architecture.fixture.compliant.trade.service.OrderService;
import org.springframework.web.bind.annotation.RestController;

/** 合规：controller 只调本模块 service、使用本模块 dto。 */
@RestController
public class BuyerOrderController {
    OrderService orderService;
    OrderDetailResponse response;
}
